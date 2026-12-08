package com.wanderly.backend.controller;

import com.wanderly.backend.GlobalExceptionHandler;
import com.wanderly.backend.dto.review.ReviewResponse;
import com.wanderly.backend.dto.review.ReviewResultResponse;
import com.wanderly.backend.service.ReviewService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ReviewControllerTest {

    private static final UsernamePasswordAuthenticationToken ANA =
            new UsernamePasswordAuthenticationToken("ana@test.com", null, List.of());

    @Mock
    private ReviewService reviewService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ReviewController(reviewService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("POST /api/reviews valid → 201 cu punctele și rank-up")
    void create_valid_returns201() throws Exception {
        UUID visitId = UUID.randomUUID();
        ReviewResponse review = new ReviewResponse(UUID.randomUUID(), "Ana", null, true, "Bánffy Palace",
                "Cluj-Napoca", null, null, 5, "Superb", null, Instant.EPOCH, Instant.EPOCH);
        when(reviewService.create(eq("ana@test.com"), any()))
                .thenReturn(new ReviewResultResponse(review, 5, 103, "EXPLORER", true));

        mockMvc.perform(post("/api/reviews").principal(ANA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"visitId\":\"" + visitId + "\",\"rating\":5,\"text\":\"Superb\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pointsAwarded").value(5))
                .andExpect(jsonPath("$.rankedUp").value(true))
                .andExpect(jsonPath("$.review.placeName").value("Bánffy Palace"));
    }

    @Test
    @DisplayName("Nota 6 sau lipsă → 400 cu eroarea pe câmpul rating, fără apel la service")
    void create_invalidRating_returns400() throws Exception {
        mockMvc.perform(post("/api/reviews").principal(ANA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tripId\":\"" + UUID.randomUUID() + "\",\"rating\":6}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.rating").value("Rating must be between 1 and 5."));
        verifyNoInteractions(reviewService);
    }

    @Test
    @DisplayName("DELETE → 204; raport fără motiv → 400")
    void delete_and_reportValidation() throws Exception {
        UUID id = UUID.randomUUID();
        mockMvc.perform(delete("/api/reviews/" + id).principal(ANA)).andExpect(status().isNoContent());
        verify(reviewService).delete("ana@test.com", id);

        mockMvc.perform(post("/api/reviews/" + id + "/reports").principal(ANA)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\" \"}"))
                .andExpect(status().isBadRequest());
    }
}
