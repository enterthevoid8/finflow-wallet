-- Atomic token-bucket rate limiter.
-- KEYS[1] = bucket key
-- ARGV[1] = capacity (max tokens)
-- ARGV[2] = refill tokens per period
-- ARGV[3] = refill period in milliseconds
-- ARGV[4] = current time in milliseconds
-- ARGV[5] = tokens requested
-- Returns 1 if the request is allowed, 0 otherwise.

local key            = KEYS[1]
local capacity       = tonumber(ARGV[1])
local refill_tokens  = tonumber(ARGV[2])
local refill_period  = tonumber(ARGV[3])
local now            = tonumber(ARGV[4])
local requested      = tonumber(ARGV[5])

local bucket = redis.call('HMGET', key, 'tokens', 'ts')
local tokens = tonumber(bucket[1])
local ts     = tonumber(bucket[2])

if tokens == nil then
    tokens = capacity
    ts = now
end

local elapsed = now - ts
if elapsed < 0 then
    elapsed = 0
end

local periods = math.floor(elapsed / refill_period)
if periods > 0 then
    tokens = math.min(capacity, tokens + (periods * refill_tokens))
    ts = ts + (periods * refill_period)
end

local allowed = 0
if tokens >= requested then
    tokens = tokens - requested
    allowed = 1
end

local ttl = math.ceil((capacity / refill_tokens) * refill_period / 1000)
if ttl < 1 then
    ttl = 1
end

redis.call('HSET', key, 'tokens', tokens, 'ts', ts)
redis.call('EXPIRE', key, ttl)

return allowed
