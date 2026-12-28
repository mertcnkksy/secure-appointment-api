package io.github.mertcnkksy.appointment;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

class AttemptLimiter {

    private static final int MAX_TRACKED_KEYS = 100_000;

    private final int maxAttempts;
    private final Cache<String, AtomicInteger> attempts;

    AttemptLimiter(int maxAttempts, Duration window, Ticker ticker) {
        this.maxAttempts = maxAttempts;
        this.attempts = Caffeine.newBuilder()
                .expireAfterWrite(window)
                .maximumSize(MAX_TRACKED_KEYS)
                .ticker(ticker)
                .build();
    }

    boolean tryAcquire(String key) {
        return attempts.get(key, ignored -> new AtomicInteger()).incrementAndGet() <= maxAttempts;
    }

    void release(String key) {
        AtomicInteger count = attempts.getIfPresent(key);
        if (count != null) {
            count.decrementAndGet();
        }
    }

    void reset(String key) {
        attempts.invalidate(key);
    }
}
