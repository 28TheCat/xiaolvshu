-- KEYS[1]: 关注列表 ZSET
-- ARGV[1]: 过期时间（秒）
-- ARGV[2..n]: 用户 ID、毫秒时间戳成对排列

local inserted = 0
for i = 2, #ARGV, 2 do
    redis.call('ZADD', KEYS[1], ARGV[i + 1], ARGV[i])
    inserted = inserted + 1
end

redis.call('EXPIRE', KEYS[1], ARGV[1])
return inserted
