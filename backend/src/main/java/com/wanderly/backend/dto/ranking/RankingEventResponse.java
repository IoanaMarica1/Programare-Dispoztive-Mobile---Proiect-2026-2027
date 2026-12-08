package com.wanderly.backend.dto.ranking;

import java.time.Instant;

public record RankingEventResponse(
        String reason,
        int points,
        int pointsAfter,
        String rankAfter,
        Instant createdAt
) {
}
