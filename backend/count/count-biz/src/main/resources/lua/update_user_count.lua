-- KEYS[1]: count:user:{userId} hash
-- ARGV[1]: counter field, ARGV[2]: per-relation event field
-- ARGV[3]: event timestamp in milliseconds, ARGV[4]: 1=follow, 0=unfollow
local countField = ARGV[1]
local eventField = ARGV[2]
local incomingTime = tonumber(ARGV[3])
local willFollow = ARGV[4] == '1'
-- Keep the counter field present even when this event is a duplicate or stale.
-- Returning the total from this script also avoids a racy follow-up HGET.
if redis.call('HEXISTS', KEYS[1], countField) == 0 then
    redis.call('HSET', KEYS[1], countField, 0)
end
local lastEvent = tonumber(redis.call('HGET', KEYS[1], eventField) or '0')
local lastTime = math.abs(lastEvent)
local wasFollowing = lastEvent > 0
local delta = 0

-- Ignore duplicates and older events. If both changes share a timestamp, unfollow wins.
if incomingTime > lastTime or (incomingTime == lastTime and wasFollowing and not willFollow) then
    if wasFollowing ~= willFollow then
        local count = tonumber(redis.call('HGET', KEYS[1], countField) or '0')
        delta = willFollow and 1 or -1
        redis.call('HSET', KEYS[1], countField, math.max(0, count + delta))
    end
    redis.call('HSET', KEYS[1], eventField, willFollow and incomingTime or -incomingTime)
end

local total = redis.call('HGET', KEYS[1], countField)
return tostring(delta) .. ':' .. total
