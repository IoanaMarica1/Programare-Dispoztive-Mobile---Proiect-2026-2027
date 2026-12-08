package com.wanderly.backend.service;

import com.wanderly.backend.dto.common.PageResponse;
import com.wanderly.backend.dto.ranking.RankingEventResponse;
import com.wanderly.backend.model.Rank;
import com.wanderly.backend.model.RankingEvent;
import com.wanderly.backend.model.RankingReason;
import com.wanderly.backend.model.User;
import com.wanderly.backend.repository.RankingEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * The ranking engine: every point a traveler earns goes through here, so it is logged with the rank it
 * led to, and nothing pays twice.
 */
@Service
@RequiredArgsConstructor
public class RankingService {

    public static final int PLACE_REVIEW_POINTS = 5;
    public static final int TRIP_REVIEW_POINTS = 15;

    private final RankingEventRepository rankingEventRepository;

    public record Award(int pointsAwarded, int totalPoints, Rank rank, boolean rankedUp) {
        static Award nothing(User user) {
            return new Award(0, user.getPoints(), Rank.forPoints(user.getPoints()), false);
        }
    }

    /**
     * Adds points and logs the event. The caller must hold the traveler's row lock
     * (UserService.getByEmailForUpdate) inside a transaction. A reference that already paid
     * (e.g. a review deleted and written again) awards nothing.
     */
    public Award award(User lockedUser, RankingReason reason, int points, String reference) {
        if (points <= 0
                || (reference != null && rankingEventRepository.existsByUserIdAndReference(lockedUser.getId(), reference))) {
            return Award.nothing(lockedUser);
        }
        Rank before = Rank.forPoints(lockedUser.getPoints());
        int total = lockedUser.getPoints() + points;
        lockedUser.setPoints(total);
        Rank after = Rank.forPoints(total);

        rankingEventRepository.save(RankingEvent.builder()
                .user(lockedUser)
                .reason(reason)
                .points(points)
                .pointsAfter(total)
                .rankAfter(after)
                .reference(reference)
                .createdAt(Instant.now())
                .build());
        return new Award(points, total, after, after != before);
    }

    @Transactional(readOnly = true)
    public PageResponse<RankingEventResponse> history(String email, Pageable pageable) {
        return PageResponse.from(rankingEventRepository.findByUserEmailOrderByCreatedAtDesc(email, pageable),
                e -> new RankingEventResponse(e.getReason().name(), e.getPoints(), e.getPointsAfter(),
                        e.getRankAfter().name(), e.getCreatedAt()));
    }
}
