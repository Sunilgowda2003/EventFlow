// WaitlistRepository.java
package com.ems.repository;
import com.ems.entity.WaitlistEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface WaitlistRepository extends JpaRepository<WaitlistEntry, Long> {
    Optional<WaitlistEntry> findFirstByEventIdAndPromotedFalseOrderByJoinedAtAsc(Long eventId);
    List<WaitlistEntry> findByEventIdOrderByJoinedAtAsc(Long eventId);
    boolean existsByEventIdAndUserEmailAndPromotedFalse(Long eventId, String userEmail);
}