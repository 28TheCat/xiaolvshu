-- KEYS[1]: 关注列表 ZSET
-- KEYS[2..n]: 每条关注关系的最后事件标记
-- ARGV[1]: 过期时间（秒）
-- ARGV[2..n]: 用户 ID、关注时间戳成对排列

-- 仅当缓存仍为空时回填，避免覆盖读取数据库期间写入 Redis 的新关注关系。
if redis.call('ZCARD', KEYS[1]) > 0 then
    return 0
end

redis.call('DEL', KEYS[1])
local inserted = 0
local eventKeyIndex = 2
for i = 2, #ARGV, 2 do
    local eventState = redis.call('GET', KEYS[eventKeyIndex])
    -- 数据库消息可能延迟；最近已取关的关系不能被旧数据库快照重新加回。
    if not eventState or string.sub(eventState, string.find(eventState, ':') + 1) ~= 'U' then
        redis.call('ZADD', KEYS[1], ARGV[i + 1], ARGV[i])
        inserted = inserted + 1
    end
    eventKeyIndex = eventKeyIndex + 1
end

if inserted > 0 then
    redis.call('EXPIRE', KEYS[1], ARGV[1])
end

return inserted
