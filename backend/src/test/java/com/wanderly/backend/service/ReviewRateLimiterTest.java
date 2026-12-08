package com.wanderly.backend.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReviewRateLimiterTest {

    private final AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-12-01T10:00:00Z"));
    private final Clock clock = new Clock() {
        public ZoneOffset getZone() { return ZoneOffset.UTC; }
        public Clock withZone(java.time.ZoneId zone) { return this; }
        public Instant instant() { return now.get(); }
    };

    @Test
    @DisplayName("A 11-a scriere în același minut → 429; după un minut se poate din nou; alt user nu e afectat")
    void check_limitsPerUserPerMinute() {
        ReviewRateLimiter limiter = new ReviewRateLimiter(clock);
        for (int i = 0; i < ReviewRateLimiter.MAX_WRITES; i++) {
            limiter.check("ana@test.com");
        }

        assertThatThrownBy(() -> limiter.check("ana@test.com"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> org.assertj.core.api.Assertions.assertThat(e.getStatusCode().value()).isEqualTo(429));
        assertThatCode(() -> limiter.check("bob@test.com")).doesNotThrowAnyException();

        now.set(now.get().plus(Duration.ofSeconds(61)));
        assertThatCode(() -> limiter.check("ana@test.com")).doesNotThrowAnyException();
    }
}
