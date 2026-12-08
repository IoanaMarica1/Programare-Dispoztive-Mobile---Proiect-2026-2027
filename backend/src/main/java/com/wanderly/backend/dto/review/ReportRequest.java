package com.wanderly.backend.dto.review;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReportRequest(
        @NotBlank(message = "Please say what is wrong with this review.")
        @Size(max = 500, message = "Reason must not contain more than 500 characters.")
        String reason
) {
}
