-- KEYS[1]: 关注列表 ZSET
-- KEYS[2]: 被关注者的粉丝列表 ZSET
-- ARGV[1]: 被关注用户 ID
-- ARGV[2]: 关注者用户 ID
-- ARGV[3]: 关注时间戳（毫秒）
-- ARGV[4]: 过期时间（秒）

if redis.call('ZCARD', KEYS[1]) >= 1000 then
    return -2
end

if redis.call('ZSCORE', KEYS[1], ARGV[1]) then
    return -3
end

redis.call('ZADD', KEYS[1], ARGV[3], ARGV[1])
redis.call('ZADD', KEYS[2], ARGV[3], ARGV[2])
redis.call('EXPIRE', KEYS[1], ARGV[4])
redis.call('EXPIRE', KEYS[2], ARGV[4])
return 0
