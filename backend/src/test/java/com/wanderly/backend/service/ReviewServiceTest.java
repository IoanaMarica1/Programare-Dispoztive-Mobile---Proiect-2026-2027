package com.wanderly.backend.service;

import com.wanderly.backend.dto.review.PendingReviewResponse;
import com.wanderly.backend.dto.review.ReportRequest;
import com.wanderly.backend.dto.review.ReviewRequest;
import com.wanderly.backend.dto.review.ReviewResultResponse;
import com.wanderly.backend.dto.review.ReviewUpdateRequest;
import com.wanderly.backend.model.Review;
import com.wanderly.backend.model.ReviewReport;
import com.wanderly.backend.model.Trip;
import com.wanderly.backend.model.User;
import com.wanderly.backend.model.Visit;
import com.wanderly.backend.repository.RankingEventRepository;
import com.wanderly.backend.repository.ReviewReportRepository;
import com.wanderly.backend.repository.ReviewRepository;
import com.wanderly.backend.repository.TripRepository;
import com.wanderly.backend.repository.UserRepository;
import com.wanderly.backend.repository.VisitRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-10T12:00:00Z"), ZoneOffset.UTC);

    @Mock private ReviewRepository reviewRepository;
    @Mock private ReviewReportRepository reportRepository;
    @Mock private VisitRepository visitRepository;
    @Mock private TripRepository tripRepository;
    @Mock private UserRepository userRepository;
    @Mock private RankingEventRepository rankingEventRepository;
    @Mock private ReviewPhotoService photoService;
    @Mock private ReviewRateLimiter rateLimiter;

    private ReviewService service;
    private User ana;
    private Visit visit;
    private Trip endedTrip;

    @BeforeEach
    void setUp() {
        service = new ReviewService(reviewRepository, reportRepository, visitRepository, tripRepository,
                new UserService(userRepository), new RankingService(rankingEventRepository), photoService,
                rateLimiter, CLOCK);
        ana = User.builder().email("ana@test.com").name("Ana").address("Cluj").age(26).build();
        ana.setPoints(98);
        ReflectionTestUtils.setField(ana, "id", 1L);
        visit = Visit.builder().user(ana).objectiveName("Bánffy Palace").city("Cluj-Napoca").country("Romania")
                .latitude(46.77).longitude(23.59).visitedAt(Instant.parse("2026-12-01T10:00:00Z")).build();
        ReflectionTestUtils.setField(visit, "id", 7L);
        endedTrip = trip(LocalDate.of(2026, 12, 9));
        lenient().when(userRepository.findByEmailForUpdate("ana@test.com")).thenReturn(Optional.of(ana));
        lenient().when(userRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(ana));
        lenient().when(reviewRepository.save(any(Review.class))).thenAnswer(i -> i.getArgument(0));
    }

    private Trip trip(LocalDate end) {
        Trip t = Trip.builder().user(ana).destination("Cluj-Napoca, Romania").latitude(46.77).longitude(23.59)
                .startDate(end.minusDays(2)).endDate(end).dayStart(LocalTime.of(9, 0)).dayEnd(LocalTime.of(18, 0)).build();
        ReflectionTestUtils.setField(t, "id", 3L);
        return t;
    }

    @Test
    @DisplayName("Recenzie la un loc vizitat → +5 puncte, trece de 100 → rank-up la Explorer")
    void create_placeReview_awardsPointsAndRanksUp() {
        when(visitRepository.findByPublicIdAndUserId(visit.getPublicId(), 1L)).thenReturn(Optional.of(visit));

        ReviewResultResponse result = service.create("ana@test.com",
                new ReviewRequest(visit.getPublicId(), null, 5, "  Superb!  "));

        assertThat(result.pointsAwarded()).isEqualTo(5);
        assertThat(result.totalPoints()).isEqualTo(103);
        assertThat(result.rank()).isEqualTo("EXPLORER");
        assertThat(result.rankedUp()).isTrue();
        assertThat(result.review().placeName()).isEqualTo("Bánffy Palace");
        assertThat(result.review().text()).isEqualTo("Superb!");
        assertThat(result.review().mine()).isTrue();
        verify(rateLimiter).check("ana@test.com");
    }

    @Test
    @DisplayName("Loc fără check-in → 404; nici loc nici excursie → 400")
    void create_withoutVisitOrTarget_isRejected() {
        UUID unknown = UUID.randomUUID();
        when(visitRepository.findByPublicIdAndUserId(unknown, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create("ana@test.com", new ReviewRequest(unknown, null, 4, null)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode().value()).isEqualTo(404));
        assertThatThrownBy(() -> service.create("ana@test.com", new ReviewRequest(null, null, 4, null)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode().value()).isEqualTo(400));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    @DisplayName("Același loc în aceeași excursie a doua oară → 409")
    void create_duplicatePlaceInTrip_conflicts() {
        when(visitRepository.findByPublicIdAndUserId(visit.getPublicId(), 1L)).thenReturn(Optional.of(visit));
        when(tripRepository.findByPublicIdAndUserEmail(endedTrip.getPublicId(), "ana@test.com")).thenReturn(Optional.of(endedTrip));
        when(reviewRepository.existsByUserIdAndVisitIdAndTripId(1L, 7L, 3L)).thenReturn(true);

        assertThatThrownBy(() -> service.create("ana@test.com",
                new ReviewRequest(visit.getPublicId(), endedTrip.getPublicId(), 4, null)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode().value()).isEqualTo(409));
    }

    @Test
    @DisplayName("Recenzia excursiei: încheiată → +15 puncte; încă în desfășurare → 422")
    void create_tripReview_onlyAfterItEnds() {
        when(tripRepository.findByPublicIdAndUserEmail(endedTrip.getPublicId(), "ana@test.com")).thenReturn(Optional.of(endedTrip));
        ReviewResultResponse result = service.create("ana@test.com",
                new ReviewRequest(null, endedTrip.getPublicId(), 4, "Nice"));
        assertThat(result.pointsAwarded()).isEqualTo(15);
        assertThat(result.review().tripDestination()).isEqualTo("Cluj-Napoca, Romania");

        Trip ongoing = trip(LocalDate.of(2026, 12, 12));
        when(tripRepository.findByPublicIdAndUserEmail(ongoing.getPublicId(), "ana@test.com")).thenReturn(Optional.of(ongoing));
        assertThatThrownBy(() -> service.create("ana@test.com", new ReviewRequest(null, ongoing.getPublicId(), 4, null)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode().value()).isEqualTo(422));
    }

    @Test
    @DisplayName("Editare → nota și textul se schimbă; recenzia altcuiva → 404")
    void update_ownOnly() {
        Review review = Review.builder().user(ana).visit(visit).rating(3).text("ok").createdAt(Instant.EPOCH).build();
        when(reviewRepository.findByPublicIdAndUserEmail(review.getPublicId(), "ana@test.com")).thenReturn(Optional.of(review));

        var updated = service.update("ana@test.com", review.getPublicId(), new ReviewUpdateRequest(5, "great"));
        assertThat(updated.rating()).isEqualTo(5);
        assertThat(updated.text()).isEqualTo("great");
        assertThat(updated.updatedAt()).isEqualTo(CLOCK.instant());

        UUID other = UUID.randomUUID();
        when(reviewRepository.findByPublicIdAndUserEmail(other, "ana@test.com")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.update("ana@test.com", other, new ReviewUpdateRequest(1, null)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode().value()).isEqualTo(404));
    }

    @Test
    @DisplayName("Ștergere → recenzia și poza ei dispar")
    void delete_removesReviewAndPhoto() {
        Review review = Review.builder().user(ana).visit(visit).rating(3).createdAt(Instant.EPOCH).build();
        review.setPhoto("/uploads/reviews/x.jpg");
        when(reviewRepository.findByPublicIdAndUserEmail(review.getPublicId(), "ana@test.com")).thenReturn(Optional.of(review));

        service.delete("ana@test.com", review.getPublicId());

        verify(reviewRepository).delete(review);
        verify(photoService).deleteAfterCommit("/uploads/reviews/x.jpg");
    }

    @Test
    @DisplayName("Raportare: propria recenzie → 400; a doua oară → 409; altfel se salvează")
    void report_rules() {
        User bob = User.builder().email("bob@test.com").name("Bob").address("Cluj").age(30).build();
        ReflectionTestUtils.setField(bob, "id", 2L);
        Review bobs = Review.builder().user(bob).visit(visit).rating(1).createdAt(Instant.EPOCH).build();
        ReflectionTestUtils.setField(bobs, "id", 11L);
        Review own = Review.builder().user(ana).visit(visit).rating(1).createdAt(Instant.EPOCH).build();
        when(reviewRepository.findByPublicId(bobs.getPublicId())).thenReturn(Optional.of(bobs));
        when(reviewRepository.findByPublicId(own.getPublicId())).thenReturn(Optional.of(own));

        assertThatThrownBy(() -> service.report("ana@test.com", own.getPublicId(), new ReportRequest("spam")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode().value()).isEqualTo(400));

        service.report("ana@test.com", bobs.getPublicId(), new ReportRequest(" spam "));
        verify(reportRepository).save(any(ReviewReport.class));

        when(reportRepository.existsByReviewIdAndReporterId(11L, 1L)).thenReturn(true);
        assertThatThrownBy(() -> service.report("ana@test.com", bobs.getPublicId(), new ReportRequest("spam")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode().value()).isEqualTo(409));
    }

    @Test
    @DisplayName("De recenzat: doar excursiile încheiate în ultimele 30 de zile și încă nerecenzate")
    void pending_onlyEndedUnreviewedRecentTrips() {
        Trip reviewed = trip(LocalDate.of(2026, 12, 8));
        Trip ongoing = trip(LocalDate.of(2026, 12, 15));
        Trip old = trip(LocalDate.of(2026, 9, 1));
        when(tripRepository.findSavedVisibleTo(any(), any()))
                .thenReturn(new PageImpl<>(List.of(endedTrip, reviewed, ongoing, old)));
        when(reviewRepository.findReviewedTripIds("ana@test.com")).thenReturn(List.of(reviewed.getPublicId()));

        List<PendingReviewResponse> pending = service.pending("ana@test.com");

        assertThat(pending).extracting(PendingReviewResponse::tripId).containsExactly(endedTrip.getPublicId());
    }
}
