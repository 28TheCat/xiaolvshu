-- KEYS[1]: 关注关系最后事件标记
-- ARGV[1]: 事件时间戳（毫秒）
-- ARGV[2]: 最终状态（F=关注，U=取关）
-- ARGV[3]: 标记过期时间（秒）
local eventTime = tonumber(ARGV[1])
local eventState = ARGV[2]
local currentEvent = redis.call('GET', KEYS[1])
if currentEvent then
    local separator = string.find(currentEvent, ':')
    local currentTime = tonumber(string.sub(currentEvent, 1, separator - 1))
    local currentState = string.sub(currentEvent, separator + 1)
    if currentTime > eventTime or (currentTime == eventTime and currentState ~= eventState) then
        return 0
    end
end
redis.call('SET', KEYS[1], ARGV[1] .. ':' .. eventState, 'EX', ARGV[3])
return 1
