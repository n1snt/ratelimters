package com.rate.limiters.ratelimiters.utils;

import com.rate.limiters.ratelimiters.models.RateLimitContext;
import com.rate.limiters.ratelimiters.models.RateLimitResult;
import com.rate.limiters.ratelimiters.models.RateLimiter;
import com.rate.limiters.ratelimiters.models.RateLimitingMethod;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

@Component(RateLimitingMethod.LEAKY_BUCKET)
public class LeakyBucketRateLimiter implements RateLimiter {

    private static class Bucket {
        private int queueSize;
        private long lastLeakTimestamp;

        Bucket(long currentTime) {
            this.queueSize = 0;
            this.lastLeakTimestamp = currentTime;
        }
    }

    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();

    @Override
    public RateLimitResult tryAcquire(RateLimitContext context) {
        long currentTime = System.nanoTime();
        Bucket bucket = buckets.computeIfAbsent(
                context.key(),
                key -> new Bucket(currentTime)
        );

        synchronized (bucket) {
            long elapsedTime = currentTime - bucket.lastLeakTimestamp;

            long processingRate = context.limit();
            long windowNanos = context.window().toNanos();

            // Calculate leaked requests
            long leakedRequests = (elapsedTime * processingRate) / windowNanos;

            // Update bucket level
            bucket.queueSize = Math.max(0, bucket.queueSize - (int) leakedRequests);

            // Update timestamp while preserving fractional elapsed time
            if (leakedRequests > 0) {
                bucket.lastLeakTimestamp += (leakedRequests * windowNanos) / processingRate;
            }

            // Bucket is full
            if (bucket.queueSize >= context.limit()) {
                long retryAfterMillis = (bucket.lastLeakTimestamp + context.window().toNanos() / context.limit() - currentTime) / 1_000_000;
                return new RateLimitResult(false, 0, Math.max(1, retryAfterMillis));
            }

            // Accept request
            bucket.queueSize++;
            return new RateLimitResult(true, context.limit() - bucket.queueSize, 0);
        }
    }
}
