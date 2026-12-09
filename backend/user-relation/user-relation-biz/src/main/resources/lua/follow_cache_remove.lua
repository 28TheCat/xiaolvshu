-- KEYS[1]: 关注者的关注列表 ZSET
-- KEYS[2]: 被关注者的粉丝列表 ZSET
-- ARGV[1]: 被关注用户 ID
-- ARGV[2]: 关注者用户 ID

local followingRemoved = redis.call('ZREM', KEYS[1], ARGV[1])
local followerRemoved = redis.call('ZREM', KEYS[2], ARGV[2])
return followingRemoved + followerRemoved
