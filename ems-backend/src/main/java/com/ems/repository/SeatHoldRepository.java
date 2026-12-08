// SeatHoldRepository.java
package com.ems.repository;
import com.ems.entity.SeatHold;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SeatHoldRepository extends JpaRepository<SeatHold, Long> {
    List<SeatHold> findByExpiresAtBefore(LocalDateTime now);
    Optional<SeatHold> findByEventIdAndUserEmail(Long eventId, String userEmail);
}