package com.ems.repository;

import com.ems.entity.Booking;
import com.ems.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByUserIdOrderByBookedAtDesc(Long userId);
    List<Booking> findByEventIdOrderByBookedAtDesc(Long eventId);
    Optional<Booking> findByBookingReference(String bookingReference);

    List<Booking> findByEventIdOrderByIdDesc(Long eventId);

    boolean existsByEventIdAndUserIdAndStatusIn(Long eventId, Long userId, List<BookingStatus> statuses);
}