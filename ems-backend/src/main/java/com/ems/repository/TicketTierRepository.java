// TicketTierRepository.java
package com.ems.repository;
import com.ems.entity.TicketTier;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TicketTierRepository extends JpaRepository<TicketTier, Long> {
    List<TicketTier> findByEventId(Long eventId);
}