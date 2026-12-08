package com.wanderly.backend.dto.review;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * A new review. visitId alone: a checked-in place. visitId + tripId: that place within the trip.
 * tripId alone: the whole trip (only once it has ended).
 */
public record ReviewRequest(
        UUID visitId,
        UUID tripId,

        @NotNull(message = "Rating is required.")
        @Min(value = 1, message = "Rating must be between 1 and 5.")
        @Max(value = 5, message = "Rating must be between 1 and 5.")
        Integer rating,

        @Size(max = 1000, message = "Review must not contain more than 1000 characters.")
        String text
) {
}
