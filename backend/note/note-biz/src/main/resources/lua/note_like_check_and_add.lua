-- KEYS: user like ZSet and shared outbox; ARGV: note ID, event JSON, event time.
if redis.call('ZSCORE', KEYS[1], ARGV[1]) ~= false then return 0 end
redis.call('ZADD', KEYS[1], ARGV[3], ARGV[1])
redis.call('ZADD', KEYS[2], ARGV[3], ARGV[2])
return 1
