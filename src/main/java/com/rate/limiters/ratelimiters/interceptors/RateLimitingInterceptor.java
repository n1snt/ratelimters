package com.rate.limiters.ratelimiters.interceptors;

import com.rate.limiters.ratelimiters.annotations.RateLimited;
import com.rate.limiters.ratelimiters.models.ErrorResponse;
import com.rate.limiters.ratelimiters.models.RateLimitContext;
import com.rate.limiters.ratelimiters.models.RateLimitResult;
import com.rate.limiters.ratelimiters.utils.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;

@Component
public class RateLimitingInterceptor implements HandlerInterceptor {

    private final RateLimiter rateLimiter;
    private final ObjectMapper objectMapper;

    public RateLimitingInterceptor(RateLimiter rateLimiter, ObjectMapper objectMapper) {
        this.rateLimiter = rateLimiter;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        RateLimited annotation = handlerMethod.getMethodAnnotation(RateLimited.class);

        if (annotation == null) {
            return true;
        }

        String endpoint = resolveEndpoint(handlerMethod);
        String clientKey = resolveClientKey(request, annotation.key());

        RateLimitContext context = new RateLimitContext(
                clientKey,
                annotation.limit(),
                Duration.ofSeconds(annotation.windowSeconds()),
                endpoint
        );

        RateLimitResult result;
        try {
            result = rateLimiter.tryAcquire(annotation.limiter(), context);
        } catch (DataAccessException exception) {
            response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(response.getWriter(), new ErrorResponse(
                    HttpStatus.SERVICE_UNAVAILABLE.value(),
                    HttpStatus.SERVICE_UNAVAILABLE.getReasonPhrase(),
                    "Rate limiter unavailable"));
            return false;
        }

        setRateLimitHeaders(response, result);

        if (!result.allowed()) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);

            ErrorResponse errorResponse = new ErrorResponse(
                    HttpStatus.TOO_MANY_REQUESTS.value(),
                    HttpStatus.TOO_MANY_REQUESTS.getReasonPhrase(),
                    "Rate limit exceeded"
            );
            objectMapper.writeValue(response.getWriter(), errorResponse);

            return false;
        }
        return true;
    }

    private String resolveEndpoint(HandlerMethod handlerMethod) {
        return handlerMethod.getBeanType().getSimpleName() + "#" + handlerMethod.getMethod().getName();
    }

    private void setRateLimitHeaders(HttpServletResponse response, RateLimitResult result) {
        response.setHeader("X-RateLimit-Remaining", String.valueOf(result.remainingTokens()));
        if (!result.allowed()) {
            long retryAfterSeconds = (long) Math.ceil(result.retryAfterMillis() / 1000.0);
            response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
        }
    }

    private String resolveClientKey(HttpServletRequest request, String keyType) {
        return switch (keyType.toUpperCase()) {
            case "IP" -> request.getRemoteAddr();
            default -> throw new IllegalArgumentException(
                    "Unsupported rate limit key type: " + keyType
            );
        };
    }
}
