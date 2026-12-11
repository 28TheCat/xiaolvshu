-- Replace the per-user bitmap from the complete current like relation.
local key = KEYS[1]
local chunkSize = 128

redis.call('DEL', key)
for first = 1, #ARGV, chunkSize do
    local args = {key}
    local last = math.min(first + chunkSize - 1, #ARGV)
    for index = first, last do
        args[#args + 1] = ARGV[index]
    end
    if first == 1 then
        redis.call('R64.SETINTARRAY', unpack(args))
    else
        redis.call('R64.APPENDINTARRAY', unpack(args))
    end
end
return #ARGV
