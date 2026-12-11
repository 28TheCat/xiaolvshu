local key = KEYS[1]
local expireSeconds = ARGV[#ARGV]
for i = 1, #ARGV - 1 do
    local digest = redis.sha1hex(ARGV[i])
    local first = tonumber(string.sub(digest, 1, 8), 16)
    local second = tonumber(string.sub(digest, 9, 16), 16)
    if second % 2 == 0 then second = second + 1 end
    for hash = 0, 6 do
        local offset = (first + hash * second) % 1048576
        redis.call('SETBIT', key, offset, 1)
    end
end
redis.call('EXPIRE', key, expireSeconds)
return 1
