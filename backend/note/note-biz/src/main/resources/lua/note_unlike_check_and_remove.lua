-- KEYS[1]: 用户笔记点赞 ZSet key
-- KEYS[2]: 取消点赞待发送事件 ZSet key
-- ARGV[1]: 笔记 ID
-- ARGV[2]: 事件 JSON
-- ARGV[3]: 入队时间（毫秒）
-- 返回 0 表示未点赞，1 表示已移除点赞关系。
if redis.call('ZSCORE', KEYS[1], ARGV[1]) == false then
    return 0
end
redis.call('ZADD', KEYS[2], ARGV[3], ARGV[2])
return redis.call('ZREM', KEYS[1], ARGV[1])
