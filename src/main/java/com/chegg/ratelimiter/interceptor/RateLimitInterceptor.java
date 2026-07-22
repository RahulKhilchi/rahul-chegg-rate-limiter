package com.chegg.ratelimiter.interceptor;

import com.chegg.ratelimiter.annotation.RateLimit;
import com.chegg.ratelimiter.dto.RateLimitResult;
import com.chegg.ratelimiter.service.RateLimiterService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private final RateLimiterService rateLimiterService;
    private final ObjectMapper objectMapper;

    public RateLimitInterceptor(RateLimiterService rateLimiterService, ObjectMapper objectMapper) {
        this.rateLimiterService = rateLimiterService;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        RateLimit rateLimit = handlerMethod.getMethodAnnotation(RateLimit.class);
        if (rateLimit == null || rateLimit.limit() < 0) {
            return true;
        }

        String clientId = getClientId(request);
        if (clientId == null || clientId.isEmpty()) {
            response.setStatus(400);
            response.getWriter().write("{\"error\": \"Missing client identification\"}");
            return false;
        }

        String endpoint = request.getRequestURI();
        String key = clientId + "_" + endpoint;

        RateLimitResult result = rateLimiterService.tryConsume(key, rateLimit.limit(), rateLimit.windowSizeInSeconds());

        request.setAttribute("rateLimitResult", result);

        response.setHeader("X-RateLimit-Limit", String.valueOf(result.getLimit()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(result.getRemaining()));
        response.setHeader("X-RateLimit-Reset", String.valueOf(result.getResetAt()));

        if (!result.isAllowed()) {
            response.setStatus(429);
            long retryAfter = result.getResetAt() - Instant.now().getEpochSecond();
            response.setHeader("Retry-After", String.valueOf(retryAfter));
            response.setContentType("application/json");

            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "Too many requests");
            errorResponse.put("retryAfterSeconds", retryAfter);

            response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
            return false;
        }

        return true;
    }

    private String getClientId(HttpServletRequest request) {
        String apiKey = request.getHeader("X-API-Key");
        if (apiKey != null && !apiKey.isEmpty()) {
            return apiKey;
        }
        return request.getRemoteAddr();
    }
}
