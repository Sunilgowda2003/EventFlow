package com.ems.service;

import com.ems.dto.EventRequest;
import com.ems.dto.EventResponse;
import com.ems.entity.*;
import com.ems.exception.BadRequestException;
import com.ems.exception.ResourceNotFoundException;
import com.ems.repository.EventRepository;
import com.ems.repository.UserRepository;
import com.ems.repository.VenueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final VenueRepository venueRepository;
    private final UserRepository userRepository;

    @Transactional
    public EventResponse createEvent(EventRequest req, String organizerEmail) {
        User organizer = userRepository.findByEmail(organizerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Organizer not found"));
        Venue venue = venueRepository.findById(req.getVenueId())
                .orElseThrow(() -> new ResourceNotFoundException("Venue not found"));

        int resolvedTotalSeats = resolveTotalSeats(req);
        BigDecimal resolvedBasePrice = resolveStartingPrice(req);

        validateEventScheduleAndCapacity(req, venue, resolvedTotalSeats, null);

        Event event = Event.builder()
                .title(req.getTitle())
                .description(req.getDescription())
                .category(req.getCategory())
                .imageUrl(req.getImageUrl())
                .startTime(req.getStartTime())
                .endTime(req.getEndTime())
                .ticketPrice(resolvedBasePrice)
                .totalSeats(resolvedTotalSeats)
                .availableSeats(resolvedTotalSeats)
                .status(EventStatus.UPCOMING)
                .venue(venue)
                .organizer(organizer)
                .build();

        if (req.getTiers() != null && !req.getTiers().isEmpty()) {
            for (EventRequest.TierDto t : req.getTiers()) {
                TicketTier tier = TicketTier.builder()
                        .name(t.getName())
                        .price(t.getPrice())
                        .totalSeats(t.getTotalSeats())
                        .availableSeats(t.getTotalSeats())
                        .event(event)
                        .build();
                event.getTiers().add(tier);
            }
        }

        return mapToResponse(eventRepository.save(event));
    }

    @Transactional
    public EventResponse updateEvent(Long eventId, EventRequest req, String organizerEmail) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        User organizer = userRepository.findByEmail(organizerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Organizer not found"));

        if (!event.getOrganizer().getId().equals(organizer.getId()) && organizer.getRole() != Role.ROLE_ADMIN) {
            throw new AccessDeniedException("You can only edit your own events");
        }

        Venue venue = venueRepository.findById(req.getVenueId())
                .orElseThrow(() -> new ResourceNotFoundException("Venue not found"));

        int resolvedTotalSeats = resolveTotalSeats(req);
        BigDecimal resolvedBasePrice = resolveStartingPrice(req);

        validateEventScheduleAndCapacity(req, venue, resolvedTotalSeats, eventId);

        int bookedSeats = event.getTotalSeats() - event.getAvailableSeats();
        if (resolvedTotalSeats < bookedSeats) {
            throw new BadRequestException("Total seats cannot be less than already booked seats (" + bookedSeats + ")");
        }

        event.setTitle(req.getTitle());
        event.setDescription(req.getDescription());
        event.setCategory(req.getCategory());
        event.setImageUrl(req.getImageUrl());
        event.setStartTime(req.getStartTime());
        event.setEndTime(req.getEndTime());
        event.setTicketPrice(resolvedBasePrice);
        event.setTotalSeats(resolvedTotalSeats);
        event.setAvailableSeats(resolvedTotalSeats - bookedSeats);
        event.setVenue(venue);

        if (req.getTiers() != null && !req.getTiers().isEmpty()) {
            event.getTiers().clear();
            for (EventRequest.TierDto t : req.getTiers()) {
                TicketTier tier = TicketTier.builder()
                        .name(t.getName())
                        .price(t.getPrice())
                        .totalSeats(t.getTotalSeats())
                        .availableSeats(t.getTotalSeats())
                        .event(event)
                        .build();
                event.getTiers().add(tier);
            }
        }

        return mapToResponse(eventRepository.save(event));
    }

    private int resolveTotalSeats(EventRequest req) {
        if (req.getTiers() != null && !req.getTiers().isEmpty()) {
            return req.getTiers().stream()
                    .mapToInt(t -> t.getTotalSeats() != null ? t.getTotalSeats() : 0)
                    .sum();
        }
        return req.getTotalSeats();
    }

    private BigDecimal resolveStartingPrice(EventRequest req) {
        if (req.getTiers() != null && !req.getTiers().isEmpty()) {
            return req.getTiers().stream()
                    .map(EventRequest.TierDto::getPrice)
                    .min(BigDecimal::compareTo)
                    .orElse(req.getTicketPrice());
        }
        return req.getTicketPrice();
    }

    private void validateEventScheduleAndCapacity(EventRequest req, Venue venue, int totalSeats, Long excludeEventId) {
        if (!req.getEndTime().isAfter(req.getStartTime())) {
            throw new BadRequestException("End time must be after start time");
        }
        if (totalSeats > venue.getMaxCapacity()) {
            throw new BadRequestException("Total seats (" + totalSeats +
                    ") exceed venue max capacity (" + venue.getMaxCapacity() + ")");
        }
        if (eventRepository.existsOverlappingEvent(venue.getId(), req.getStartTime(), req.getEndTime(), excludeEventId)) {
            throw new BadRequestException("Venue is already booked for the selected time window");
        }
    }

    public Page<EventResponse> getUpcomingEventsPaged(String category, String keyword, Pageable pageable) {
        Page<Event> page;
        if (category != null && !category.isBlank()) {
            page = eventRepository.findByStatusAndCategoryIgnoreCase(EventStatus.UPCOMING, category, pageable);
        } else if (keyword != null && !keyword.isBlank()) {
            page = eventRepository.findByStatusAndTitleContainingIgnoreCase(EventStatus.UPCOMING, keyword, pageable);
        } else {
            page = eventRepository.findByStatus(EventStatus.UPCOMING, pageable);
        }
        return page.map(this::mapToResponse);
    }

    public List<EventResponse> getOrganizerEvents(String organizerEmail) {
        User organizer = userRepository.findByEmail(organizerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Organizer not found"));
        return eventRepository.findByOrganizerIdOrderByStartTimeDesc(organizer.getId())
                .stream().map(this::mapToResponse).toList();
    }

    @Transactional
    public EventResponse cancelEvent(Long eventId, String organizerEmail) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        User organizer = userRepository.findByEmail(organizerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Organizer not found"));

        if (!event.getOrganizer().getId().equals(organizer.getId()) && organizer.getRole() != Role.ROLE_ADMIN) {
            throw new AccessDeniedException("You can only cancel your own events");
        }
        event.setStatus(EventStatus.CANCELLED);
        return mapToResponse(eventRepository.save(event));
    }

    // Automatically marks expired UPCOMING events as COMPLETED every 5 minutes
    @Scheduled(fixedRate = 300000)
    @Transactional
    public void completeExpiredEvents() {
        List<Event> expired = eventRepository.findByStatusAndEndTimeBefore(EventStatus.UPCOMING, LocalDateTime.now());
        if (!expired.isEmpty()) {
            expired.forEach(e -> e.setStatus(EventStatus.COMPLETED));
            eventRepository.saveAll(expired);
        }
    }

    public EventResponse mapToResponse(Event e) {
        List<EventResponse.TierResponse> tierDtos = e.getTiers() == null
                ? Collections.emptyList()
                : e.getTiers().stream()
                    .map(t -> EventResponse.TierResponse.builder()
                            .id(t.getId())
                            .name(t.getName())
                            .price(t.getPrice())
                            .totalSeats(t.getTotalSeats())
                            .availableSeats(t.getAvailableSeats())
                            .build())
                    .toList();

        return EventResponse.builder()
                .id(e.getId())
                .title(e.getTitle())
                .description(e.getDescription())
                .category(e.getCategory())
                .imageUrl(e.getImageUrl())
                .startTime(e.getStartTime())
                .endTime(e.getEndTime())
                .ticketPrice(e.getTicketPrice())
                .totalSeats(e.getTotalSeats())
                .availableSeats(e.getAvailableSeats())
                .status(e.getStatus().name())
                .venueId(e.getVenue().getId())
                .venueName(e.getVenue().getName())
                .venueAddress(e.getVenue().getAddress())
                .venueCity(e.getVenue().getCity())
                .organizerName(e.getOrganizer().getName())
                .tiers(tierDtos)
                .build();
    }

    public EventResponse getEventById(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        return mapToResponse(event);
    }
}