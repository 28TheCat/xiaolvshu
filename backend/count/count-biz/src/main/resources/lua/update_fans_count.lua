-- KEYS: 粉丝数、关系事件版本；ARGV: 事件时间、关系类型（1 关注，0 取关）。
local fansKey = KEYS[1]
local versionKey = KEYS[2]
local incomingTime = tonumber(ARGV[1])
local willFollow = ARGV[2] == '1'
local lastEvent = tonumber(redis.call('GET', versionKey) or '0')
local wasFollowing = lastEvent > 0
local lastTime = math.abs(lastEvent)

-- 只应用更新版本；同一毫秒冲突时取关优先。
if incomingTime <= lastTime and not (incomingTime == lastTime and wasFollowing and not willFollow) then
    return 0
end

local currentCount = tonumber(redis.call('GET', fansKey) or '0')
local delta = 0
if wasFollowing ~= willFollow then
    delta = willFollow and 1 or -1
end
local nextCount = math.max(0, currentCount + delta)
local nextVersion = willFollow and ARGV[1] or '-' .. ARGV[1]
redis.call('MSET', fansKey, tostring(nextCount), versionKey, nextVersion)
return delta
