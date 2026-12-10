-- KEYS[1]: 关注者的关注列表 ZSET
-- KEYS[2]: 被关注者的粉丝列表 ZSET
-- KEYS[3]: 此关注关系的最后事件标记
-- ARGV[1]: 关注时间戳（毫秒）
-- ARGV[2]: 被关注用户 ID
-- ARGV[3]: 关注者用户 ID
-- ARGV[4]: 过期时间（秒）
-- ARGV[5]: 关系事件标记保留时间（秒）

local eventTime = tonumber(ARGV[1])
local currentEvent = redis.call('GET', KEYS[3])
if currentEvent then
    local separator = string.find(currentEvent, ':')
    local currentTime = tonumber(string.sub(currentEvent, 1, separator - 1))
    local currentState = string.sub(currentEvent, separator + 1)
    if currentTime > eventTime or (currentTime == eventTime and currentState ~= 'F') then
        return 0
    end
end

-- Lua 原子比较事件版本并更新两个 ZSet；同一事件重放时结果幂等。
redis.call('SET', KEYS[3], ARGV[1] .. ':F', 'EX', ARGV[5])
redis.call('ZADD', KEYS[1], ARGV[1], ARGV[2])
redis.call('ZADD', KEYS[2], ARGV[1], ARGV[3])
redis.call('EXPIRE', KEYS[1], ARGV[4])
redis.call('EXPIRE', KEYS[2], ARGV[4])
return 1
