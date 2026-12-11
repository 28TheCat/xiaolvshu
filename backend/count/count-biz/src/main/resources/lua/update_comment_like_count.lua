-- ARGV contains ordered userId, desiredLiked pairs.
-- KEYS[1] stores each user's last applied state; KEYS[2] is the optional cached comment counter.
local delta = 0
for i = 1, #ARGV, 2 do
    local userId = ARGV[i]
    local desired = ARGV[i + 1]
    local previous = redis.call('HGET', KEYS[1], userId)
    if previous ~= desired then
        redis.call('HSET', KEYS[1], userId, desired)
        if previous == '1' then delta = delta - 1 end
        if desired == '1' then delta = delta + 1 end
    end
end
if delta ~= 0 and redis.call('EXISTS', KEYS[2]) == 1 then
    redis.call('HINCRBY', KEYS[2], 'likeTotal', delta)
end
return delta
