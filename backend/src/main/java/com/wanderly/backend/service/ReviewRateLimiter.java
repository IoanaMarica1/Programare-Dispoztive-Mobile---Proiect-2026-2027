package com.wanderly.backend.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * At most {@value #MAX_WRITES} review writes (create, edit, delete, photo, report) per traveler per minute.
 * In memory: enough for one backend instance; it resets on restart.
 */
@Component
public class ReviewRateLimiter {

    static final int MAX_WRITES = 10;
    static final Duration WINDOW = Duration.ofMinutes(1);

    private final Map<String, Deque<Instant>> writes = new ConcurrentHashMap<>();
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public ReviewRateLimiter() {
        this(Clock.systemUTC());
    }

    ReviewRateLimiter(Clock clock) {
        this.clock = clock;
    }

    public void check(String email) {
        Instant now = clock.instant();
        Deque<Instant> recent = writes.computeIfAbsent(email, k -> new ArrayDeque<>());
        synchronized (recent) {
            while (!recent.isEmpty() && !recent.peekFirst().isAfter(now.minus(WINDOW))) {
                recent.pollFirst();
            }
            if (recent.size() >= MAX_WRITES) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "Too many reviews in a short time. Try again in a minute.");
            }
            recent.addLast(now);
        }
    }
}
