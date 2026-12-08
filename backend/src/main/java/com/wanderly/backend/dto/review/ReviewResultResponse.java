package com.wanderly.backend.dto.review;

/** A new review, with the points it earned. rankedUp: show the celebration screen. */
public record ReviewResultResponse(
        ReviewResponse review,
        int pointsAwarded,
        int totalPoints,
        String rank,
        boolean rankedUp
) {
}
