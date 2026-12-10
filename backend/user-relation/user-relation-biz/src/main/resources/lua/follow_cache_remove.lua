-- KEYS[1]: 关注者的关注列表 ZSET
-- KEYS[2]: 被关注者的粉丝列表 ZSET
-- KEYS[3]: 此关注关系的最后事件标记
-- ARGV[1]: 事件时间戳（毫秒）
-- ARGV[2]: 被关注用户 ID
-- ARGV[3]: 关注者用户 ID
-- ARGV[4]: 关系事件标记保留时间（秒）

local eventTime = tonumber(ARGV[1])
local currentEvent = redis.call('GET', KEYS[3])
if currentEvent then
    local separator = string.find(currentEvent, ':')
    local currentTime = tonumber(string.sub(currentEvent, 1, separator - 1))
    local currentState = string.sub(currentEvent, separator + 1)
    if currentTime > eventTime or (currentTime == eventTime and currentState ~= 'U') then
        return 0
    end
end

redis.call('SET', KEYS[3], ARGV[1] .. ':U', 'EX', ARGV[4])
redis.call('ZREM', KEYS[1], ARGV[2])
redis.call('ZREM', KEYS[2], ARGV[3])
return 1
