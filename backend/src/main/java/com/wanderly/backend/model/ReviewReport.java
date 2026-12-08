package com.wanderly.backend.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/** A traveler flagging someone else's review as inappropriate. Reviewed by hand in the database for now. */
@Entity
@Table(name = "review_reports")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class ReviewReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "review_id", nullable = false)
    private Review review;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reporter_id", nullable = false)
    private User reporter;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Builder
    public ReviewReport(Review review, User reporter, String reason, Instant createdAt) {
        this.review = review;
        this.reporter = reporter;
        this.reason = reason;
        this.createdAt = createdAt;
    }
}
