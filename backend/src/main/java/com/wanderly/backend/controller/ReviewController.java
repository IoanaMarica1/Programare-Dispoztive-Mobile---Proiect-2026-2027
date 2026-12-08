package com.wanderly.backend.controller;

import com.wanderly.backend.dto.common.PageResponse;
import com.wanderly.backend.dto.review.PendingReviewResponse;
import com.wanderly.backend.dto.review.ReportRequest;
import com.wanderly.backend.dto.review.ReviewRequest;
import com.wanderly.backend.dto.review.ReviewResponse;
import com.wanderly.backend.dto.review.ReviewResultResponse;
import com.wanderly.backend.dto.review.ReviewUpdateRequest;
import com.wanderly.backend.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private static final int MAX_PAGE_SIZE = 50;

    private final ReviewService reviewService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewResultResponse create(Authentication authentication, @Valid @RequestBody ReviewRequest request) {
        return reviewService.create(authentication.getName(), request);
    }

    @PutMapping("/{reviewId}")
    public ReviewResponse update(Authentication authentication, @PathVariable UUID reviewId,
                                 @Valid @RequestBody ReviewUpdateRequest request) {
        return reviewService.update(authentication.getName(), reviewId, request);
    }

    @DeleteMapping("/{reviewId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication authentication, @PathVariable UUID reviewId) {
        reviewService.delete(authentication.getName(), reviewId);
    }

    @PostMapping(value = "/{reviewId}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ReviewResponse uploadPhoto(Authentication authentication, @PathVariable UUID reviewId,
                                      @RequestParam("file") MultipartFile file) {
        return reviewService.uploadPhoto(authentication.getName(), reviewId, file);
    }

    @PostMapping("/{reviewId}/reports")
    @ResponseStatus(HttpStatus.CREATED)
    public void report(Authentication authentication, @PathVariable UUID reviewId,
                       @Valid @RequestBody ReportRequest request) {
        reviewService.report(authentication.getName(), reviewId, request);
    }

    @GetMapping("/mine")
    public PageResponse<ReviewResponse> mine(Authentication authentication,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return reviewService.mine(authentication.getName(), pageable(page, size));
    }

    @GetMapping("/place")
    public PageResponse<ReviewResponse> forPlace(Authentication authentication,
                                                 @RequestParam String name, @RequestParam String city,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return reviewService.forPlace(authentication.getName(), name, city, pageable(page, size));
    }

    @GetMapping("/pending")
    public List<PendingReviewResponse> pending(Authentication authentication) {
        return reviewService.pending(authentication.getName());
    }

    private Pageable pageable(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE));
    }
}
