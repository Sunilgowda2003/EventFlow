package com.ems.repository;

import com.ems.entity.EventReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EventReviewRepository extends JpaRepository<EventReview, Long> {
    List<EventReview> findByEventIdOrderByCreatedAtDesc(Long eventId);
    boolean existsByEventIdAndUserId(Long eventId, Long userId);

    @Query("SELECT COALESCE(AVG(r.rating), 0.0) FROM EventReview r WHERE r.eventId = :eventId")
    Double findAverageRatingByEventId(@Param("eventId") Long eventId);
}