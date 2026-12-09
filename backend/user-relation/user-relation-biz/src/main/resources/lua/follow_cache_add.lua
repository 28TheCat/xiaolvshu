-- KEYS[1]: 关注者的关注列表 ZSET
-- KEYS[2]: 被关注者的粉丝列表 ZSET
-- ARGV[1]: 关注时间戳（毫秒）
-- ARGV[2]: 被关注用户 ID
-- ARGV[3]: 关注者用户 ID
-- ARGV[4]: 过期时间（秒）

-- NX 使重复 MQ 消息幂等，同时可修复两个索引中缺失的一侧。
redis.call('ZADD', KEYS[1], 'NX', ARGV[1], ARGV[2])
redis.call('ZADD', KEYS[2], 'NX', ARGV[1], ARGV[3])
redis.call('EXPIRE', KEYS[1], ARGV[4])
redis.call('EXPIRE', KEYS[2], ARGV[4])
return 1
