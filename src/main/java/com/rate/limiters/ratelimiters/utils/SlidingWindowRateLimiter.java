
package com.rate.limiters.ratelimiters.utils;

import com.rate.limiters.ratelimiters.models.RateLimitContext;
import com.rate.limiters.ratelimiters.models.RateLimitResult;
import com.rate.limiters.ratelimiters.models.RateLimiter;
import com.rate.limiters.ratelimiters.models.RateLimitingMethod;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

@Component(RateLimitingMethod.SLIDING_WINDOW)
public class SlidingWindowRateLimiter implements RateLimiter {

    private final ConcurrentHashMap<String, Deque<Long>> requestLogs = new ConcurrentHashMap<>();

    @Override
    public RateLimitResult tryAcquire(RateLimitContext context) {
        long windowNanos = context.window().toNanos();

        Deque<Long> timestamps = requestLogs.computeIfAbsent(context.key(), key -> new ArrayDeque<>());

        synchronized (timestamps) {
            long currentTime = System.nanoTime();
            long windowStart = currentTime - windowNanos;

            // 1. Remove expired request timestamps
            while (!timestamps.isEmpty() && timestamps.peekFirst() <= windowStart) {
                timestamps.pollFirst();
            }

            // 2. Check whether rate limit is exceeded
            if (timestamps.size() >= context.limit()) {
                // Earliest request will expire first
                long oldestTimestamp = timestamps.peekFirst();
                long retryAfterNanos =
                        oldestTimestamp + windowNanos - currentTime;
                long retryAfterMillis =
                        (retryAfterNanos + 999_999) / 1_000_000;
                return new RateLimitResult(false, 0, retryAfterMillis);
            }

            // 3. Accept request and record timestamp
            timestamps.addLast(currentTime);
            return new RateLimitResult(true, context.limit() - timestamps.size(), 0);
        }
    }
}
