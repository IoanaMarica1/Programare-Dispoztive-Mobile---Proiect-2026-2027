package com.wanderly.backend.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "ranking_events")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class RankingEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RankingReason reason;

    @Column(nullable = false)
    private Integer points;

    @Column(name = "points_after", nullable = false)
    private Integer pointsAfter;

    @Enumerated(EnumType.STRING)
    @Column(name = "rank_after", nullable = false, length = 20)
    private Rank rankAfter;

    @Column(length = 120)
    private String reference;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Builder
    public RankingEvent(User user, RankingReason reason, Integer points, Integer pointsAfter,
                        Rank rankAfter, String reference, Instant createdAt) {
        this.user = user;
        this.reason = reason;
        this.points = points;
        this.pointsAfter = pointsAfter;
        this.rankAfter = rankAfter;
        this.reference = reference;
        this.createdAt = createdAt;
    }
}
