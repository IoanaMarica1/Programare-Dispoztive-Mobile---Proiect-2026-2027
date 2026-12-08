package com.wanderly.backend.dto.review;

import java.time.LocalDate;
import java.util.UUID;

/** A trip that has ended and that the traveler hasn't reviewed yet: the app prompts for it. */
public record PendingReviewResponse(
        UUID tripId,
        String destination,
        LocalDate startDate,
        LocalDate endDate
) {
}
