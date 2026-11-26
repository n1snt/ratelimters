package com.rate.limiters.ratelimiters.registry;

import com.rate.limiters.ratelimiters.models.RateLimiter;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class RateLimiterRegistry {
    private final Map<String, RateLimiter> limiters;

    public RateLimiterRegistry(Map<String, RateLimiter> limiters) {
        this.limiters = limiters;
    }

    public RateLimiter getLimiter(String name) {
        return limiters.get(name);
    }
}
