-- Add or promote comments while retaining only the 500 highest scored members.
local zsetKey = KEYS[1]
local limit = 500

if redis.call('EXISTS', zsetKey) == 0 then
    return -1
end

for i = 1, #ARGV, 2 do
    local member = ARGV[i]
    local score = tonumber(ARGV[i + 1])
    if member and score then
        local currentScore = redis.call('ZSCORE', zsetKey, member)
        local size = redis.call('ZCARD', zsetKey)
        if currentScore or size < limit then
            redis.call('ZADD', zsetKey, score, member)
        else
            local minimum = redis.call('ZRANGE', zsetKey, 0, 0, 'WITHSCORES')
            if #minimum == 2 and score > tonumber(minimum[2]) then
                redis.call('ZREM', zsetKey, minimum[1])
                redis.call('ZADD', zsetKey, score, member)
            end
        end
    end
end

return 0
