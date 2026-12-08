package com.wanderly.backend.service;

import com.wanderly.backend.dto.common.PageResponse;
import com.wanderly.backend.dto.review.PendingReviewResponse;
import com.wanderly.backend.dto.review.ReportRequest;
import com.wanderly.backend.dto.review.ReviewRequest;
import com.wanderly.backend.dto.review.ReviewResponse;
import com.wanderly.backend.dto.review.ReviewResultResponse;
import com.wanderly.backend.dto.review.ReviewUpdateRequest;
import com.wanderly.backend.model.RankingReason;
import com.wanderly.backend.model.Review;
import com.wanderly.backend.model.ReviewReport;
import com.wanderly.backend.model.Trip;
import com.wanderly.backend.model.User;
import com.wanderly.backend.model.Visit;
import com.wanderly.backend.repository.ReviewReportRepository;
import com.wanderly.backend.repository.ReviewRepository;
import com.wanderly.backend.repository.TripRepository;
import com.wanderly.backend.repository.VisitRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Reviews of checked-in places and of whole trips. A place can only be reviewed after a check-in there
 * (which already enforced the 150 m rule), a trip only once it has ended; one review per place per trip.
 */
@Service
public class ReviewService {

    /** Pending trip reviews: only trips that ended within this many days are prompted for. */
    static final int PENDING_DAYS = 30;
    private static final int PENDING_SCAN = 100;

    private final ReviewRepository reviewRepository;
    private final ReviewReportRepository reportRepository;
    private final VisitRepository visitRepository;
    private final TripRepository tripRepository;
    private final UserService userService;
    private final RankingService rankingService;
    private final ReviewPhotoService photoService;
    private final ReviewRateLimiter rateLimiter;
    private final Clock clock;

    @Autowired
    public ReviewService(ReviewRepository reviewRepository, ReviewReportRepository reportRepository,
                         VisitRepository visitRepository, TripRepository tripRepository, UserService userService,
                         RankingService rankingService, ReviewPhotoService photoService,
                         ReviewRateLimiter rateLimiter) {
        this(reviewRepository, reportRepository, visitRepository, tripRepository, userService, rankingService,
                photoService, rateLimiter, Clock.systemDefaultZone());
    }

    ReviewService(ReviewRepository reviewRepository, ReviewReportRepository reportRepository,
                  VisitRepository visitRepository, TripRepository tripRepository, UserService userService,
                  RankingService rankingService, ReviewPhotoService photoService,
                  ReviewRateLimiter rateLimiter, Clock clock) {
        this.reviewRepository = reviewRepository;
        this.reportRepository = reportRepository;
        this.visitRepository = visitRepository;
        this.tripRepository = tripRepository;
        this.userService = userService;
        this.rankingService = rankingService;
        this.photoService = photoService;
        this.rateLimiter = rateLimiter;
        this.clock = clock;
    }

    @Transactional
    public ReviewResultResponse create(String email, ReviewRequest request) {
        if (request.visitId() == null && request.tripId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a place or a trip to review.");
        }
        rateLimiter.check(email);

        // Locked: points are added below, and two identical reviews must not both pay.
        User user = userService.getByEmailForUpdate(email);
        Trip trip = request.tripId() == null ? null : findVisibleTrip(request.tripId(), email);
        Visit visit = request.visitId() == null ? null
                : visitRepository.findByPublicIdAndUserId(request.visitId(), user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Check in at this place before reviewing it."));

        if (visit == null && trip.getEndDate().isAfter(today())) {
            throw new ResponseStatusException(HttpStatusCode.valueOf(422),
                    "You can review this trip once it has ended.");
        }
        if (alreadyReviewed(user, trip, visit)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, visit == null
                    ? "You already reviewed this trip. Edit your review instead."
                    : "You already reviewed this place. Edit your review instead.");
        }

        Instant now = clock.instant();
        Review review = reviewRepository.save(Review.builder()
                .user(user)
                .trip(trip)
                .visit(visit)
                .rating(request.rating())
                .text(clean(request.text()))
                .createdAt(now)
                .build());

        RankingService.Award award = visit == null
                ? rankingService.award(user, RankingReason.TRIP_REVIEW, RankingService.TRIP_REVIEW_POINTS,
                "review:trip:" + trip.getPublicId())
                : rankingService.award(user, RankingReason.PLACE_REVIEW, RankingService.PLACE_REVIEW_POINTS,
                "review:place:" + visit.getPublicId() + ":" + (trip == null ? "-" : trip.getPublicId()));

        return new ReviewResultResponse(toResponse(review, email), award.pointsAwarded(), award.totalPoints(),
                award.rank().name(), award.rankedUp());
    }

    @Transactional
    public ReviewResponse update(String email, UUID reviewId, ReviewUpdateRequest request) {
        rateLimiter.check(email);
        Review review = ownReview(reviewId, email);
        review.setRating(request.rating());
        review.setText(clean(request.text()));
        review.setUpdatedAt(clock.instant());
        return toResponse(review, email);
    }

    /** Deleting keeps the points already earned; writing the review again does not pay a second time. */
    @Transactional
    public void delete(String email, UUID reviewId) {
        rateLimiter.check(email);
        Review review = ownReview(reviewId, email);
        photoService.deleteAfterCommit(review.getPhoto());
        reviewRepository.delete(review);
    }

    @Transactional
    public ReviewResponse uploadPhoto(String email, UUID reviewId, MultipartFile file) {
        rateLimiter.check(email);
        Review review = ownReview(reviewId, email);
        String oldPhoto = review.getPhoto();
        review.setPhoto(photoService.store(review.getPublicId(), file));
        review.setUpdatedAt(clock.instant());
        photoService.deleteAfterCommit(oldPhoto);
        return toResponse(review, email);
    }

    @Transactional
    public void report(String email, UUID reviewId, ReportRequest request) {
        rateLimiter.check(email);
        Review review = reviewRepository.findByPublicId(reviewId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review not found."));
        User reporter = userService.getByEmail(email);
        if (review.getUser().getId().equals(reporter.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot report your own review.");
        }
        if (reportRepository.existsByReviewIdAndReporterId(review.getId(), reporter.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already reported this review.");
        }
        reportRepository.save(ReviewReport.builder()
                .review(review)
                .reporter(reporter)
                .reason(request.reason().trim())
                .createdAt(clock.instant())
                .build());
    }

    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> mine(String email, Pageable pageable) {
        return PageResponse.from(reviewRepository.findByUserEmailOrderByCreatedAtDesc(email, pageable),
                r -> toResponse(r, email));
    }

    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> forPlace(String email, String name, String city, Pageable pageable) {
        return PageResponse.from(reviewRepository.findForPlace(name.trim(), city.trim(), pageable),
                r -> toResponse(r, email));
    }

    /** Saved trips that ended in the last {@value #PENDING_DAYS} days and have no trip review yet, newest first. */
    @Transactional(readOnly = true)
    public List<PendingReviewResponse> pending(String email) {
        LocalDate today = today();
        Set<UUID> reviewed = new HashSet<>(reviewRepository.findReviewedTripIds(email));
        return tripRepository.findSavedVisibleTo(email, PageRequest.of(0, PENDING_SCAN)).stream()
                .filter(t -> !t.getEndDate().isAfter(today) && !t.getEndDate().isBefore(today.minusDays(PENDING_DAYS)))
                .filter(t -> !reviewed.contains(t.getPublicId()))
                .sorted((a, b) -> b.getEndDate().compareTo(a.getEndDate()))
                .map(t -> new PendingReviewResponse(t.getPublicId(), t.getDestination(), t.getStartDate(), t.getEndDate()))
                .toList();
    }

    private boolean alreadyReviewed(User user, Trip trip, Visit visit) {
        if (visit == null) return reviewRepository.existsByUserIdAndTripIdAndVisitIsNull(user.getId(), trip.getId());
        if (trip == null) return reviewRepository.existsByUserIdAndVisitIdAndTripIsNull(user.getId(), visit.getId());
        return reviewRepository.existsByUserIdAndVisitIdAndTripId(user.getId(), visit.getId(), trip.getId());
    }

    private Trip findVisibleTrip(UUID tripId, String email) {
        return tripRepository.findByPublicIdAndUserEmail(tripId, email)
                .or(() -> tripRepository.findSavedForMember(tripId, email))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found."));
    }

    private Review ownReview(UUID reviewId, String email) {
        return reviewRepository.findByPublicIdAndUserEmail(reviewId, email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review not found."));
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private static String clean(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }

    private ReviewResponse toResponse(Review r, String viewerEmail) {
        Visit visit = r.getVisit();
        Trip trip = r.getTrip();
        return new ReviewResponse(
                r.getPublicId(),
                r.getUser().getName(),
                r.getUser().getProfilePicture(),
                r.getUser().getEmail().equals(viewerEmail),
                visit == null ? null : visit.getObjectiveName(),
                visit == null ? null : visit.getCity(),
                trip == null ? null : trip.getPublicId(),
                trip == null ? null : trip.getDestination(),
                r.getRating(),
                r.getText(),
                r.getPhoto(),
                r.getCreatedAt(),
                r.getUpdatedAt());
    }
}
