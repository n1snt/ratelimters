package com.rate.limiters.ratelimiters.utils;

import com.rate.limiters.ratelimiters.models.RateLimitContext;
import com.rate.limiters.ratelimiters.models.RateLimitResult;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

@Component
public class RateLimiter {

    @SuppressWarnings("rawtypes")
    private static final RedisScript<List> SCRIPT = RedisScript.of(
            new ClassPathResource("redis/rate-limit.lua"), List.class);

    private final StringRedisTemplate redis;

    public RateLimiter(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public RateLimitResult tryAcquire(String algorithm, RateLimitContext context) {
        long windowMillis = context.window().toMillis();
        if (context.limit() <= 0 || windowMillis <= 0) {
            throw new IllegalArgumentException("Rate limit and window must be positive (at least 1ms)");
        }
        String key = "ratelimit:" + algorithm + ":" + context.endpoint() + ":" + context.key();
        List<?> result = Objects.requireNonNull(redis.execute(SCRIPT, List.of(key), algorithm,
                Integer.toString(context.limit()), Long.toString(windowMillis)));
        return new RateLimitResult(((Number) result.get(0)).longValue() == 1,
                Double.parseDouble(result.get(1).toString()), ((Number) result.get(2)).longValue());
    }
}
