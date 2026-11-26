package com.rate.limiters.ratelimiters.models;

import java.time.Duration;

public record RateLimitContext(
        String key,
        int limit,
        Duration window,
        String endpoint
) {
}
