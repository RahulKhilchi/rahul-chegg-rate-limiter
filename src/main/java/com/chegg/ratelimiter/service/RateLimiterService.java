package com.chegg.ratelimiter.service;

import com.chegg.ratelimiter.dto.RateLimitResult;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class RateLimiterService {

    private final Map<String, Window> store = new ConcurrentHashMap<>();

    private static class Window {
        final AtomicInteger count;
        final long resetAt;

        Window(long resetAt) {
            this.count = new AtomicInteger(1); // First request
            this.resetAt = resetAt;
        }
    }

    /**
     * Checks if a request is allowed based on the Fixed Window Counter algorithm.
     *
     * @param key                 The unique key for the client + endpoint.
     * @param limit               Max requests per window.
     * @param windowSizeInSeconds The size of the window in seconds.
     * @return RateLimitResult containing headers and if it's allowed.
     */
    public RateLimitResult tryConsume(String key, int limit, int windowSizeInSeconds) {
        long now = Instant.now().getEpochSecond();
        
        // Calculate the reset timestamp for the current window.
        // E.g., if windowSize is 60, time is divided into 60s discrete windows.
        long windowStart = (now / windowSizeInSeconds) * windowSizeInSeconds;
        long resetAt = windowStart + windowSizeInSeconds;

        String windowKey = key + ":" + windowStart;

        Window window = store.compute(windowKey, (k, w) -> {
            if (w == null) {
                return new Window(resetAt);
            }
            w.count.incrementAndGet();
            return w;
        });

        int currentCount = window.count.get();
        boolean allowed = currentCount <= limit;
        int remaining = Math.max(0, limit - currentCount);
        
        return new RateLimitResult(allowed, limit, remaining, resetAt);
    }

    /**
     * Cleans up expired windows from the store.
     */
    public void cleanup() {
        long now = Instant.now().getEpochSecond();
        store.entrySet().removeIf(entry -> entry.getValue().resetAt <= now);
    }
}
