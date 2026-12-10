-- 每条事件占三个 KEYS（关注数、粉丝数、关系版本）和两个 ARGV（事件时间、标签）。
local original = {}
local pending = {}

local function read(key)
    if pending[key] ~= nil then
        return pending[key]
    end
    if original[key] == nil then
        original[key] = redis.call('GET', key)
    end
    return original[key]
end

local function increment(key, delta)
    pending[key] = tostring(math.max(0, tonumber(read(key) or '0') + delta))
end

local changes = 0
for i = 1, #ARGV, 2 do
    local followingKey = KEYS[(i - 1) / 2 * 3 + 1]
    local fansKey = KEYS[(i - 1) / 2 * 3 + 2]
    local versionKey = KEYS[(i - 1) / 2 * 3 + 3]
    local incomingTime = tonumber(ARGV[i])
    local willFollow = ARGV[i + 1] == 'Follow'
    local lastEvent = tonumber(read(versionKey) or '0')
    local wasFollowing = lastEvent > 0
    local lastTime = math.abs(lastEvent)

    -- 正数表示关注，负数表示取关。同一毫秒内的冲突以取关为准。
    if incomingTime > lastTime or (incomingTime == lastTime and wasFollowing and not willFollow) then
        pending[versionKey] = willFollow and ARGV[i] or '-' .. ARGV[i]
        if wasFollowing ~= willFollow then
            local delta = willFollow and 1 or -1
            increment(followingKey, delta)
            increment(fansKey, delta)
            changes = changes + 1
        end
    end
end

local writes = {}
for key, value in pairs(pending) do
    if value ~= original[key] then
        writes[#writes + 1] = key
        writes[#writes + 1] = value
    end
end
if #writes > 0 then
    -- 在所有版本与计数校验完成后，每个变化的键只写一次。
    redis.call('MSET', unpack(writes))
end
return changes
