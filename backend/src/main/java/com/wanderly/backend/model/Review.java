package com.wanderly.backend.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

/** A traveler's review of a checked-in place (visit, optionally within a trip) or of a whole trip. */
@Entity
@Table(name = "reviews")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Null for a place reviewed outside any trip.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trip_id")
    private Trip trip;

    // Null for a review of the whole trip.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "visit_id")
    private Visit visit;

    @Setter
    @Column(nullable = false)
    private Integer rating;

    @Setter
    @Column(length = 1000)
    private String text;

    @Setter
    @Column(length = 255)
    private String photo;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Setter
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Builder
    public Review(User user, Trip trip, Visit visit, Integer rating, String text, Instant createdAt) {
        this.user = user;
        this.trip = trip;
        this.visit = visit;
        this.rating = rating;
        this.text = text;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    public boolean isTripReview() {
        return visit == null;
    }
}
