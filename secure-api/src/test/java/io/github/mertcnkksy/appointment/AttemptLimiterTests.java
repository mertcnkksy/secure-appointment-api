package io.github.mertcnkksy.appointment;

import com.github.benmanes.caffeine.cache.Ticker;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class AttemptLimiterTests {

    private static final Duration WINDOW = Duration.ofMinutes(5);

    @Test
    void attemptsAreAllowedAgainAfterTheWindow() {
        AtomicLong now = new AtomicLong();
        AttemptLimiter limiter = new AttemptLimiter(1, WINDOW, now::get);

        assertThat(limiter.tryAcquire("anahtar")).isTrue();
        assertThat(limiter.tryAcquire("anahtar")).isFalse();

        now.addAndGet(WINDOW.plusSeconds(1).toNanos());
        assertThat(limiter.tryAcquire("anahtar")).isTrue();
    }

    @Test
    void parallelAttemptsCannotExceedTheLimit() {
        AttemptLimiter limiter = new AttemptLimiter(5, WINDOW, Ticker.systemTicker());

        long allowed = IntStream.range(0, 1_000).parallel()
                .filter(attempt -> limiter.tryAcquire("anahtar"))
                .count();

        assertThat(allowed).isEqualTo(5L);
    }
}
