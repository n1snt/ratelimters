local key = KEYS[1]
local algorithm = ARGV[1]
local limit = tonumber(ARGV[2])
local window = tonumber(ARGV[3])
local time = redis.call('TIME')
local now = tonumber(time[1]) * 1000 + math.floor(tonumber(time[2]) / 1000)

if algorithm == 'TOKEN_BUCKET' then
    local state = redis.call('HMGET', key, 'tokens', 'updated')
    local tokens = tonumber(state[1]) or limit
    local updated = tonumber(state[2]) or now
    now = math.max(now, updated)
    tokens = math.min(limit, tokens + (now - updated) * limit / window)
    local allowed = 0
    local retry = 0
    if tokens >= 1 then
        tokens = tokens - 1
        allowed = 1
    else
        retry = math.max(1, math.ceil((1 - tokens) * window / limit))
    end
    redis.call('HSET', key, 'tokens', tokens, 'updated', now)
    redis.call('PEXPIRE', key, math.max(1, math.ceil((limit - tokens) * window / limit)))
    -- Lua's numeric replies truncate fractions, so return remaining capacity as a string.
    return {allowed, tostring(allowed == 1 and tokens or 0), retry}
elseif algorithm == 'LEAKY_BUCKET' then
    local state = redis.call('HMGET', key, 'size', 'updated')
    local size = tonumber(state[1]) or 0
    local updated = tonumber(state[2]) or now
    now = math.max(now, updated)
    local interval = window / limit
    local leaked = math.floor((now - updated) / interval)
    size = math.max(0, size - leaked)
    if size == 0 then
        updated = now
    else
        updated = updated + leaked * interval
    end
    local allowed = 0
    local retry = 0
    if size < limit then
        size = size + 1
        allowed = 1
    else
        retry = math.max(1, math.ceil(updated + interval - now))
    end
    redis.call('HSET', key, 'size', size, 'updated', updated)
    redis.call('PEXPIRE', key, math.max(1, math.ceil(updated + size * interval - now)))
    return {allowed, tostring(limit - size), retry}
elseif algorithm == 'FIXED_WINDOW' then
    local start = now - now % window
    local state = redis.call('HMGET', key, 'start', 'count')
    local count = 0
    if tonumber(state[1]) == start then
        count = tonumber(state[2])
    end
    local ttl = start + window - now
    if count >= limit then
        return {0, '0', ttl}
    end
    count = count + 1
    redis.call('HSET', key, 'start', start, 'count', count)
    redis.call('PEXPIRE', key, ttl)
    return {1, tostring(limit - count), 0}
elseif algorithm == 'SLIDING_WINDOW' then
    redis.call('ZREMRANGEBYSCORE', key, '-inf', now - window)
    local count = redis.call('ZCARD', key)
    if count >= limit then
        local oldest = redis.call('ZRANGE', key, 0, 0, 'WITHSCORES')
        return {0, '0', math.max(1, tonumber(oldest[2]) + window - now)}
    end
    -- Count disambiguates requests accepted in the same millisecond.
    redis.call('ZADD', key, now, string.format('%.0f', now) .. ':' .. count)
    redis.call('PEXPIRE', key, window)
    return {1, tostring(limit - count - 1), 0}
else
    return redis.error_reply('Unknown rate limiting algorithm')
end
