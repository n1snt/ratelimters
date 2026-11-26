package com.rate.limiters.ratelimiters.models;

public class RateLimitingMethod {
    public static final String TOKEN_BUCKET = "TOKEN_BUCKET";
    public static final String LEAKY_BUCKET = "LEAKY_BUCKET";
    public static final String FIXED_WINDOW = "FIXED_WINDOW";
    public static final String SLIDING_WINDOW = "SLIDING_WINDOW";
}
