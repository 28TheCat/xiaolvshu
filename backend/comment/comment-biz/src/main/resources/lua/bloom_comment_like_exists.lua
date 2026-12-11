local key = KEYS[1]
if redis.call('EXISTS', key) == 0 then
    return -1
end
local digest = redis.sha1hex(ARGV[1])
local first = tonumber(string.sub(digest, 1, 8), 16)
local second = tonumber(string.sub(digest, 9, 16), 16)
if second % 2 == 0 then second = second + 1 end
local bits = 1048576
for i = 0, 6 do
    local offset = (first + i * second) % bits
    if redis.call('GETBIT', key, offset) == 0 then return 0 end
end
return 1
