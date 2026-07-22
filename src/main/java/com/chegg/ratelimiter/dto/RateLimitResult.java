package com.chegg.ratelimiter.dto;

public class RateLimitResult {
    private final boolean allowed;
    private final int limit;
    private final int remaining;
    private final long resetAt;
    
    public RateLimitResult(boolean allowed, int limit, int remaining, long resetAt) {
        this.allowed = allowed;
        this.limit = limit;
        this.remaining = remaining;
        this.resetAt = resetAt;
    }

    public boolean isAllowed() {
        return allowed;
    }

    public int getLimit() {
        return limit;
    }

    public int getRemaining() {
        return remaining;
    }

    public long getResetAt() {
        return resetAt;
    }
}
