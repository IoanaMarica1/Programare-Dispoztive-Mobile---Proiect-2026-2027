package com.wanderly.backend.dto.visit;

public record VisitResultResponse(
        VisitResponse visit,
        boolean firstVisit,
        int pointsAwarded,
        int totalPoints,
        // The traveler's rank after this check-in; rankedUp: show the celebration screen.
        String rank,
        boolean rankedUp
) {
}
