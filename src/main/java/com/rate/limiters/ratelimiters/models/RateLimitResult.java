package com.rate.limiters.ratelimiters.models;

public record RateLimitResult(
        boolean allowed,
        double remainingTokens,
        long retryAfterMillis
) {
}
