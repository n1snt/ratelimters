package com.rate.limiters.ratelimiters.utils;

import com.rate.limiters.ratelimiters.models.*;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component(value = RateLimitingMethod.TOKEN_BUCKET)
public class TokenBucketRateLimiter implements RateLimiter {

    private static class Bucket {
        double tokens;
        long lastRefillNanos;
    }

    private record BucketKey(String client, String endpoint) { }

    private final Map<BucketKey, Bucket> buckets = new HashMap<>();

    @Override
    public synchronized RateLimitResult tryAcquire(RateLimitContext context) {
        long windowNanos = context.window().toNanos();
        double refillRate = context.limit() / (windowNanos / 1_000_000_000.0);
        long now = System.nanoTime();

        BucketKey key = new BucketKey(context.key(), context.endpoint());
        Bucket bucketByKey = buckets.computeIfAbsent(key, ignored -> {
            Bucket bucket = new Bucket();
            bucket.tokens = context.limit();
            bucket.lastRefillNanos = now;
            return bucket;
        });

        double elapsedSeconds = (now - bucketByKey.lastRefillNanos) / 1_000_000_000.0;
        bucketByKey.tokens = Math.min(context.limit(), bucketByKey.tokens + elapsedSeconds * refillRate);
        bucketByKey.lastRefillNanos = now;

        // Check if request can go through
        if (bucketByKey.tokens >= 1) {
            bucketByKey.tokens--;
            return new RateLimitResult(true, bucketByKey.tokens, bucketByKey.lastRefillNanos);
        }
        long retryAfterMillis = (long) Math.ceil(
                (1 - bucketByKey.tokens) / refillRate * 1000
        );
        return new RateLimitResult(false, 0, retryAfterMillis);
    }
}
