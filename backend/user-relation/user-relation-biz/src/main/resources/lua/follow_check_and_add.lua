-- KEYS[1]: 关注列表 ZSET
-- KEYS[2]: 被关注者的粉丝列表 ZSET
-- KEYS[3]: 此关注关系的最后事件标记
-- KEYS[4]: 关注/取关消息 outbox ZSET
-- ARGV[1]: 被关注用户 ID（关注列表成员）
-- ARGV[2]: 关注者用户 ID（粉丝列表成员）
-- ARGV[3]: 关注时间戳（毫秒）
-- ARGV[4]: 过期时间（秒）
-- ARGV[5]: 关系事件标记保留时间（秒）
-- ARGV[6]: 待发送 MQ outbox 事件 JSON

local incomingTime = tonumber(ARGV[3])
local currentEvent = redis.call('GET', KEYS[3])
local currentTime
if currentEvent then
    local separator = string.find(currentEvent, ':')
    currentTime = tonumber(string.sub(currentEvent, 1, separator - 1))
    if currentTime > incomingTime then
        return -5
    end
end

if redis.call('EXISTS', KEYS[1]) == 0 then
    return -1
end

local followingSize = redis.call('ZCARD', KEYS[1])
if followingSize >= 1000 then
    return -2
end

if redis.call('ZSCORE', KEYS[1], ARGV[1]) then
    return -3
end

-- 同一 Lua 脚本内执行，保证两个关系索引一起更新。
local eventTime = ARGV[3]
local outboxEvent = ARGV[6]
-- 同一关系可能在一毫秒内连续切换，保证 MQ 版本和 outbox 顺序严格递增。
if currentTime == incomingTime then
    eventTime = tostring(incomingTime + 1)
    local envelope = cjson.decode(outboxEvent)
    local payload = cjson.decode(envelope.payload)
    payload.eventTime = incomingTime + 1
    envelope.payload = cjson.encode(payload)
    outboxEvent = cjson.encode(envelope)
end

-- Lua 命令报错不会回滚已执行的写入，先校验后续命令使用的键类型。
local followersType = redis.call('TYPE', KEYS[2]).ok
local outboxType = redis.call('TYPE', KEYS[4]).ok
if (followersType ~= 'none' and followersType ~= 'zset')
    or (outboxType ~= 'none' and outboxType ~= 'zset') then
    return redis.error_reply('关系索引或 MQ outbox 类型错误')
end

redis.call('ZADD', KEYS[1], eventTime, ARGV[1])
redis.call('ZADD', KEYS[2], eventTime, ARGV[2])
redis.call('EXPIRE', KEYS[1], ARGV[4])
redis.call('EXPIRE', KEYS[2], ARGV[4])
redis.call('SET', KEYS[3], eventTime .. ':F', 'EX', ARGV[5])
redis.call('ZADD', KEYS[4], eventTime, outboxEvent)
return 0
