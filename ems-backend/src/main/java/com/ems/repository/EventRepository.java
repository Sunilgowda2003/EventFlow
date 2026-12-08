package com.ems.repository;

import com.ems.entity.Event;
import com.ems.entity.EventStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long> {

    List<Event> findByStatusOrderByStartTimeAsc(EventStatus status);

    Page<Event> findByStatus(EventStatus status, Pageable pageable);

    Page<Event> findByStatusAndCategoryIgnoreCase(EventStatus status, String category, Pageable pageable);

    Page<Event> findByStatusAndTitleContainingIgnoreCase(EventStatus status, String keyword, Pageable pageable);

    List<Event> findByStatusAndEndTimeBefore(EventStatus status, LocalDateTime now);

    List<Event> findByOrganizerIdOrderByStartTimeDesc(Long organizerId);

    @Query("SELECT COUNT(e) > 0 FROM Event e WHERE e.venue.id = :venueId AND e.status = 'UPCOMING' " +
           "AND (:excludeEventId IS NULL OR e.id <> :excludeEventId) " +
           "AND (e.startTime < :endTime AND e.endTime > :startTime)")
    boolean existsOverlappingEvent(@Param("venueId") Long venueId,
                                   @Param("startTime") LocalDateTime startTime,
                                   @Param("endTime") LocalDateTime endTime,
                                   @Param("excludeEventId") Long excludeEventId);
}