-- KEYS: user collection ZSet, shared outbox, outbox sequence, user Roaring64 bitmap, loaded marker.
-- ARGV: note ID, event JSON, event time.
local bitmapReady = redis.call('EXISTS', KEYS[4]) == 1
if not bitmapReady and redis.call('EXISTS', KEYS[5]) == 1 then
    local likeIds = redis.call('ZRANGE', KEYS[1], 0, -1)
    local chunkSize = 128
    for first = 1, #likeIds, chunkSize do
        local args = {KEYS[4]}
        local last = math.min(first + chunkSize - 1, #likeIds)
        for index = first, last do args[#args + 1] = likeIds[index] end
        if first == 1 then
            redis.call('R64.SETINTARRAY', unpack(args))
        else
            redis.call('R64.APPENDINTARRAY', unpack(args))
        end
    end
    bitmapReady = redis.call('EXISTS', KEYS[4]) == 1
end
if bitmapReady then
    if redis.call('R64.GETBIT', KEYS[4], ARGV[1]) == 1 then return 0 end
elseif redis.call('ZSCORE', KEYS[1], ARGV[1]) ~= false then
    return 0
end

-- An initialized empty bitmap can be populated directly. Without a loaded marker,
-- retain the exact ZSet-only compatibility path instead of creating a partial bitmap.
if bitmapReady or redis.call('EXISTS', KEYS[5]) == 1 then
    redis.call('R64.SETBIT', KEYS[4], ARGV[1], 1)
end
redis.call('ZADD', KEYS[1], ARGV[3], ARGV[1])
local current = tonumber(redis.call('GET', KEYS[3]) or '0')
local tail = redis.call('ZREVRANGE', KEYS[2], 0, 0, 'WITHSCORES')
local tailScore = tail[2] and tonumber(tail[2]) or 0
local sequence = math.max(current, tailScore, tonumber(ARGV[3])) + 1
redis.call('SET', KEYS[3], sequence)
-- Preserve 64-bit IDs. The publisher copies the ZSet score into event.sequence.
redis.call('ZADD', KEYS[2], sequence, ARGV[2])
return 1
