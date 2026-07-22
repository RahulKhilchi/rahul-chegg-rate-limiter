package com.chegg.ratelimiter.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class MemoryCleanupTask {

    private final RateLimiterService rateLimiterService;

    public MemoryCleanupTask(RateLimiterService rateLimiterService) {
        this.rateLimiterService = rateLimiterService;
    }

    /**
     * Periodically cleans up expired rate limit windows to prevent memory leaks.
     * Runs every 10 seconds.
     */
    @Scheduled(fixedRate = 10000)
    public void cleanupExpiredWindows() {
        rateLimiterService.cleanup();
    }
}
