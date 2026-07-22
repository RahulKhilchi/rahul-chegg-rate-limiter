package com.chegg.ratelimiter.service;

import com.chegg.ratelimiter.dto.RateLimitResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class RateLimiterServiceTest {

    private RateLimiterService rateLimiterService;

    @BeforeEach
    void setUp() {
        rateLimiterService = new RateLimiterService();
    }

    @Test
    void testBasicRateLimiting() {
        String key = "client1_testEndpoint";
        int limit = 5;
        int windowSize = 60;

        // First 5 requests should be allowed
        for (int i = 0; i < 5; i++) {
            RateLimitResult result = rateLimiterService.tryConsume(key, limit, windowSize);
            assertTrue(result.isAllowed(), "Request " + (i + 1) + " should be allowed");
            assertEquals(limit - i - 1, result.getRemaining());
            assertEquals(limit, result.getLimit());
            assertTrue(result.getResetAt() > Instant.now().getEpochSecond());
        }

        // 6th request should be blocked
        RateLimitResult result = rateLimiterService.tryConsume(key, limit, windowSize);
        assertFalse(result.isAllowed(), "Request 6 should be blocked");
        assertEquals(0, result.getRemaining());
    }

    @Test
    void testIndependentCounters() {
        String key1 = "client1_testEndpoint";
        String key2 = "client2_testEndpoint";
        int limit = 2;
        int windowSize = 60;

        // client1 uses all requests
        rateLimiterService.tryConsume(key1, limit, windowSize);
        rateLimiterService.tryConsume(key1, limit, windowSize);
        RateLimitResult result1 = rateLimiterService.tryConsume(key1, limit, windowSize);
        assertFalse(result1.isAllowed());

        // client2 should still be allowed
        RateLimitResult result2 = rateLimiterService.tryConsume(key2, limit, windowSize);
        assertTrue(result2.isAllowed());
        assertEquals(1, result2.getRemaining());
    }
}
