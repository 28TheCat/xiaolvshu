-- Shared GCRA limiter state per consumer group.
-- ARGV[1]: current permits per second
local rate = tonumber(ARGV[1])
local capacity = math.max(1, math.floor(rate))
local interval = 1000000 / rate
local burstTolerance = (capacity - 1) * interval

local time = redis.call('TIME')
local now = tonumber(time[1]) * 1000000 + tonumber(time[2])
local theoreticalArrival = tonumber(redis.call('HGET', KEYS[1], 'tat'))
local previousRate = tonumber(redis.call('HGET', KEYS[1], 'rate'))

if theoreticalArrival then
    -- Preserve the already-scheduled eligibility time across dynamic rate changes.
    if previousRate and previousRate ~= rate then
        local oldCapacity = math.max(1, math.floor(previousRate))
        local oldInterval = 1000000 / previousRate
        local oldTolerance = (oldCapacity - 1) * oldInterval
        theoreticalArrival = theoreticalArrival - oldTolerance + burstTolerance
    end
else
    theoreticalArrival = now
end

local waitMicros = math.max(0, theoreticalArrival - burstTolerance - now)
local nextArrival = math.max(now, theoreticalArrival) + interval
redis.call('HSET', KEYS[1], 'tat', nextArrival, 'rate', rate)

-- Keep state until all reserved permits and the burst window have elapsed.
local ttlMillis = math.max(1000, math.ceil((nextArrival - now + burstTolerance) / 1000))
redis.call('PEXPIRE', KEYS[1], ttlMillis)
return math.ceil(waitMicros)
