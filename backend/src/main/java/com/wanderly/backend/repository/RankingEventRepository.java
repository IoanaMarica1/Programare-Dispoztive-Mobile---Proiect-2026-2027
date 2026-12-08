package com.wanderly.backend.repository;

import com.wanderly.backend.model.RankingEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RankingEventRepository extends JpaRepository<RankingEvent, Long> {

    boolean existsByUserIdAndReference(Long userId, String reference);

    Page<RankingEvent> findByUserEmailOrderByCreatedAtDesc(String email, Pageable pageable);
}
