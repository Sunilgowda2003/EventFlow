package com.ems.service;

import com.ems.entity.Event;
import com.ems.entity.SeatHold;
import com.ems.entity.TicketTier;
import com.ems.exception.BadRequestException;
import com.ems.repository.EventRepository;
import com.ems.repository.SeatHoldRepository;
import com.ems.repository.TicketTierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SeatHoldService {

    private final SeatHoldRepository seatHoldRepository;
    private final EventRepository eventRepository;
    private final TicketTierRepository tierRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Transactional
    public SeatHold holdSeats(Long eventId, Long tierId, Integer seatCount, String userEmail) {
        releaseExistingUserHold(eventId, userEmail);

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new BadRequestException("Event not found"));

        if (tierId != null) {
            TicketTier tier = tierRepository.findById(tierId)
                    .orElseThrow(() -> new BadRequestException("Ticket tier not found"));
            if (tier.getAvailableSeats() < seatCount) {
                throw new BadRequestException("Not enough seats available in " + tier.getName());
            }
            tier.setAvailableSeats(tier.getAvailableSeats() - seatCount);
            tierRepository.save(tier);
        }

        if (event.getAvailableSeats() < seatCount) {
            throw new BadRequestException("Not enough seats available to hold");
        }
        event.setAvailableSeats(event.getAvailableSeats() - seatCount);
        eventRepository.save(event);

        SeatHold hold = SeatHold.builder()
                .eventId(eventId)
                .tierId(tierId)
                .userEmail(userEmail)
                .seatCount(seatCount)
                .expiresAt(LocalDateTime.now().plusMinutes(5))
                .build();

        SeatHold saved = seatHoldRepository.save(hold);
        broadcastSeatCount(event);
        return saved;
    }

    @Transactional
    public void releaseExistingUserHold(Long eventId, String userEmail) {
        seatHoldRepository.findByEventIdAndUserEmail(eventId, userEmail).ifPresent(hold -> {
            restoreHoldInventory(hold);
            seatHoldRepository.delete(hold);
        });
    }

    @Transactional
    public void consumeHoldOnBooking(Long eventId, String userEmail) {
        seatHoldRepository.findByEventIdAndUserEmail(eventId, userEmail)
                .ifPresent(seatHoldRepository::delete);
    }

    @Scheduled(fixedRate = 15000)
    @Transactional
    public void releaseExpiredHolds() {
        List<SeatHold> expired = seatHoldRepository.findByExpiresAtBefore(LocalDateTime.now());
        for (SeatHold hold : expired) {
            restoreHoldInventory(hold);
            seatHoldRepository.delete(hold);
        }
    }

    private void restoreHoldInventory(SeatHold hold) {
        eventRepository.findById(hold.getEventId()).ifPresent(event -> {
            event.setAvailableSeats(event.getAvailableSeats() + hold.getSeatCount());
            eventRepository.save(event);
            if (hold.getTierId() != null) {
                tierRepository.findById(hold.getTierId()).ifPresent(tier -> {
                    tier.setAvailableSeats(tier.getAvailableSeats() + hold.getSeatCount());
                    tierRepository.save(tier);
                });
            }
            broadcastSeatCount(event);
        });
    }

    public void broadcastSeatCount(Event event) {
        Map<String, Object> payload = Map.of(
                "eventId", event.getId(),
                "availableSeats", event.getAvailableSeats()
        );
        messagingTemplate.convertAndSend(
                "/topic/events/" + event.getId() + "/seats",
                (Object) payload
        );
    }
}