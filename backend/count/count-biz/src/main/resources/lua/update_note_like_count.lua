-- KEYS: note count and pair state hash; ARGV: event id, action, monotonic ordering version.
if redis.call('HGET', KEYS[2], 'eventId') == ARGV[1] then return 0 end
local incomingVersion = tonumber(ARGV[3])
local lastVersion = tonumber(redis.call('HGET', KEYS[2], 'version') or '0')
if incomingVersion <= lastVersion then return 0 end
local wasLiked = redis.call('HGET', KEYS[2], 'liked') == '1'
local willLike = ARGV[2] == 'LIKE'
local delta = 0
if wasLiked ~= willLike then
    delta = willLike and 1 or -1
    local count = math.max(0, tonumber(redis.call('GET', KEYS[1]) or '0') + delta)
    redis.call('SET', KEYS[1], tostring(count))
end
redis.call('HSET', KEYS[2], 'eventId', ARGV[1], 'liked', willLike and '1' or '0', 'version', incomingVersion)
return delta
