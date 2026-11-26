
package com.rate.limiters.ratelimiters.utils;

import com.rate.limiters.ratelimiters.models.RateLimitContext;
import com.rate.limiters.ratelimiters.models.RateLimitResult;
import com.rate.limiters.ratelimiters.models.RateLimiter;
import com.rate.limiters.ratelimiters.models.RateLimitingMethod;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

@Component(RateLimitingMethod.FIXED_WINDOW)
public class FixedWindowRateLimiter implements RateLimiter {

    private static class WindowCounter {
        private long windowStart;
        private int requestCount;

        WindowCounter(long windowStart) {
            this.windowStart = windowStart;
            this.requestCount = 0;
        }
    }

    private final ConcurrentHashMap<String, WindowCounter> counters = new ConcurrentHashMap<>();

    @Override
    public RateLimitResult tryAcquire(RateLimitContext context) {

        long currentTime = System.currentTimeMillis();

        long windowMillis = context.window().toMillis();

        // Identify the current fixed window
        long currentWindowStart = (currentTime / windowMillis) * windowMillis;

        WindowCounter counter = counters.computeIfAbsent(context.key(), key -> new WindowCounter(currentWindowStart));

        synchronized (counter) {

            // Check if we have entered a new window
            if (counter.windowStart != currentWindowStart) {
                counter.windowStart = currentWindowStart;
                counter.requestCount = 0;
            }

            // Check rate limit
            if (counter.requestCount >= context.limit()) {
                long retryAfterMillis = currentWindowStart + windowMillis - currentTime;
                return new RateLimitResult(
                        false,
                        0,
                        retryAfterMillis
                );
            }

            // Accept request
            counter.requestCount++;
            return new RateLimitResult(
                    true,
                    context.limit() - counter.requestCount,
                    0
            );
        }
    }
}
