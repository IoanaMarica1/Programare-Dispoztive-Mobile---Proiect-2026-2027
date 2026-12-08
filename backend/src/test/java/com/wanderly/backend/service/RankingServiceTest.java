package com.wanderly.backend.service;

import com.wanderly.backend.model.Rank;
import com.wanderly.backend.model.RankingEvent;
import com.wanderly.backend.model.RankingReason;
import com.wanderly.backend.model.User;
import com.wanderly.backend.repository.RankingEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RankingServiceTest {

    @Mock
    private RankingEventRepository repository;

    private RankingService rankingService;
    private User user;

    @BeforeEach
    void setUp() {
        rankingService = new RankingService(repository);
        user = User.builder().email("ana@test.com").name("Ana").address("Cluj").age(26).build();
        ReflectionTestUtils.setField(user, "id", 1L);
    }

    @Test
    @DisplayName("Rangurile din brief: 0 Tourist, 100 Explorer, 300 Navigator, 700 Pathfinder, 1500 Legend")
    void rank_thresholds() {
        assertThat(Rank.forPoints(0)).isEqualTo(Rank.TOURIST);
        assertThat(Rank.forPoints(99)).isEqualTo(Rank.TOURIST);
        assertThat(Rank.forPoints(100)).isEqualTo(Rank.EXPLORER);
        assertThat(Rank.forPoints(299)).isEqualTo(Rank.EXPLORER);
        assertThat(Rank.forPoints(300)).isEqualTo(Rank.NAVIGATOR);
        assertThat(Rank.forPoints(700)).isEqualTo(Rank.PATHFINDER);
        assertThat(Rank.forPoints(5000)).isEqualTo(Rank.LEGEND);
    }

    @Test
    @DisplayName("Puncte sub pragul următor → se adună și se loghează evenimentul, fără rank-up")
    void award_belowThreshold_logsEventWithoutRankUp() {
        user.setPoints(80);

        RankingService.Award award = rankingService.award(user, RankingReason.PLACE_REVIEW, 5, "review:x");

        assertThat(award.pointsAwarded()).isEqualTo(5);
        assertThat(award.totalPoints()).isEqualTo(85);
        assertThat(award.rankedUp()).isFalse();
        assertThat(user.getPoints()).isEqualTo(85);
        ArgumentCaptor<RankingEvent> event = ArgumentCaptor.forClass(RankingEvent.class);
        verify(repository).save(event.capture());
        assertThat(event.getValue().getReason()).isEqualTo(RankingReason.PLACE_REVIEW);
        assertThat(event.getValue().getPointsAfter()).isEqualTo(85);
        assertThat(event.getValue().getRankAfter()).isEqualTo(Rank.TOURIST);
        assertThat(event.getValue().getReference()).isEqualTo("review:x");
    }

    @Test
    @DisplayName("Puncte care trec pragul de 100 → rankedUp și rangul Explorer")
    void award_crossingThreshold_ranksUp() {
        user.setPoints(95);

        RankingService.Award award = rankingService.award(user, RankingReason.CHECK_IN, 10, "visit:1");

        assertThat(award.rankedUp()).isTrue();
        assertThat(award.rank()).isEqualTo(Rank.EXPLORER);
    }

    @Test
    @DisplayName("Aceeași referință deja plătită (recenzie ștearsă și rescrisă) → 0 puncte, nimic logat")
    void award_referenceAlreadyPaid_awardsNothing() {
        user.setPoints(40);
        when(repository.existsByUserIdAndReference(1L, "review:trip:t1")).thenReturn(true);

        RankingService.Award award = rankingService.award(user, RankingReason.TRIP_REVIEW, 15, "review:trip:t1");

        assertThat(award.pointsAwarded()).isZero();
        assertThat(award.totalPoints()).isEqualTo(40);
        assertThat(user.getPoints()).isEqualTo(40);
        verify(repository, never()).save(any());
    }
}
