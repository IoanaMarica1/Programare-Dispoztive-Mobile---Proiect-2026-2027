package com.wanderly.backend.repository;

import com.wanderly.backend.model.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    // Only the author's reviews; someone else's id looks like a missing review.
    @EntityGraph(attributePaths = {"user", "trip", "visit"})
    Optional<Review> findByPublicIdAndUserEmail(UUID publicId, String email);

    @EntityGraph(attributePaths = "user")
    Optional<Review> findByPublicId(UUID publicId);

    boolean existsByUserIdAndVisitIdAndTripId(Long userId, Long visitId, Long tripId);

    boolean existsByUserIdAndVisitIdAndTripIsNull(Long userId, Long visitId);

    boolean existsByUserIdAndTripIdAndVisitIsNull(Long userId, Long tripId);

    @EntityGraph(attributePaths = {"user", "trip", "visit"})
    Page<Review> findByUserEmailOrderByCreatedAtDesc(String email, Pageable pageable);

    /** Everyone's reviews of one place, matched the way visits are (name and city, any case). */
    @EntityGraph(attributePaths = {"user", "trip", "visit"})
    @Query(value = """
            SELECT r FROM Review r
            WHERE LOWER(r.visit.objectiveName) = LOWER(:name) AND LOWER(r.visit.city) = LOWER(:city)
            ORDER BY r.createdAt DESC
            """,
            countQuery = """
            SELECT COUNT(r) FROM Review r
            WHERE LOWER(r.visit.objectiveName) = LOWER(:name) AND LOWER(r.visit.city) = LOWER(:city)
            """)
    Page<Review> findForPlace(@Param("name") String name, @Param("city") String city, Pageable pageable);

    /** Trips the traveler already reviewed as a whole. */
    @Query("SELECT r.trip.publicId FROM Review r WHERE r.user.email = :email AND r.visit IS NULL")
    List<UUID> findReviewedTripIds(@Param("email") String email);

    @Query("SELECT r.photo FROM Review r WHERE r.user.email = :email AND r.photo IS NOT NULL")
    List<String> findPhotosByUserEmail(@Param("email") String email);
}
