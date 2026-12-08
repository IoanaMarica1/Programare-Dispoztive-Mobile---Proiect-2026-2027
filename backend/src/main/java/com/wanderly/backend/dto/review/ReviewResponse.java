package com.wanderly.backend.dto.review;

import java.time.Instant;
import java.util.UUID;

public record ReviewResponse(
        UUID id,
        String authorName,
        String authorAvatar,
        boolean mine,
        // Null for a trip review.
        String placeName,
        String city,
        // Null for a place reviewed outside a trip.
        UUID tripId,
        String tripDestination,
        int rating,
        String text,
        String photo,
        Instant createdAt,
        Instant updatedAt
) {
}
