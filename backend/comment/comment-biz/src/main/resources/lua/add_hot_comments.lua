-- Add new comments only when the note's hot-comment cache has been initialized.
local zsetKey = KEYS[1]
local limit = 500

if redis.call('EXISTS', zsetKey) == 0 then
    return -1
end

for i = 1, #ARGV, 2 do
    local member = ARGV[i]
    local score = tonumber(ARGV[i + 1])
    if member and score then
        local currentSize = redis.call('ZCARD', zsetKey)
        if currentSize < limit or redis.call('ZSCORE', zsetKey, member) then
            redis.call('ZADD', zsetKey, score, member)
        else
            break
        end
    end
end

return 0
