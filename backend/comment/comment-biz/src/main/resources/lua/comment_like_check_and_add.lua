-- KEYS: user's liked comments, shared outbox, outbox sequence; ARGV: comment ID, event JSON, event time.
if redis.call('ZSCORE', KEYS[1], ARGV[1]) ~= false then return 0 end
redis.call('ZADD', KEYS[1], ARGV[3], ARGV[1])
local current = tonumber(redis.call('GET', KEYS[3]) or '0')
local tail = redis.call('ZREVRANGE', KEYS[2], 0, 0, 'WITHSCORES')
local tailScore = tail[2] and tonumber(tail[2]) or 0
local sequence = math.max(current, tailScore, tonumber(ARGV[3])) + 1
redis.call('SET', KEYS[3], sequence)
redis.call('ZADD', KEYS[2], sequence, ARGV[2])
return 1
