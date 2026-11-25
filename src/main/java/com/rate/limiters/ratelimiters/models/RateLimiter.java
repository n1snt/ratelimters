package com.rate.limiters.ratelimiters.models;

public interface RateLimiter {
    RateLimitResult tryAcquire(RateLimitContext context);
}
