package com.ems.controller;

import com.ems.dto.EventRequest;
import com.ems.dto.EventResponse;
import com.ems.entity.SeatHold;
import com.ems.entity.User;
import com.ems.entity.WaitlistEntry;
import com.ems.exception.BadRequestException;
import com.ems.exception.ResourceNotFoundException;
import com.ems.repository.EventRepository;
import com.ems.repository.UserRepository;
import com.ems.repository.WaitlistRepository;
import com.ems.service.EventService;
import com.ems.service.ReviewService;
import com.ems.service.SeatHoldService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;
    private final SeatHoldService seatHoldService;
    private final WaitlistRepository waitlistRepository;
    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final ReviewService reviewService;

    @PostMapping
    public ResponseEntity<EventResponse> createEvent(@Valid @RequestBody EventRequest request,
                                                     Authentication authentication) {
        EventResponse created = eventService.createEvent(request, authentication.getName());
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<Page<EventResponse>> getEvents(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "9") int size,
            @RequestParam(defaultValue = "startTime") String sortBy) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortBy).ascending());
        return ResponseEntity.ok(eventService.getUpcomingEventsPaged(category, keyword, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EventResponse> getEventById(@PathVariable Long id) {
        return ResponseEntity.ok(eventService.getEventById(id));
    }

    @GetMapping("/my-events")
    public ResponseEntity<List<EventResponse>> getOrganizerEvents(Authentication authentication) {
        return ResponseEntity.ok(eventService.getOrganizerEvents(authentication.getName()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EventResponse> updateEvent(@PathVariable Long id,
                                                     @Valid @RequestBody EventRequest request,
                                                     Authentication authentication) {
        return ResponseEntity.ok(eventService.updateEvent(id, request, authentication.getName()));
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<EventResponse> cancelEvent(@PathVariable Long id,
                                                     Authentication authentication) {
        return ResponseEntity.ok(eventService.cancelEvent(id, authentication.getName()));
    }

    @PostMapping("/{id}/hold")
    public ResponseEntity<SeatHold> holdSeats(@PathVariable Long id,
                                              @RequestParam(required = false) Long tierId,
                                              @RequestParam(defaultValue = "1") Integer seatCount,
                                              Authentication authentication) {
        SeatHold hold = seatHoldService.holdSeats(id, tierId, seatCount, authentication.getName());
        return ResponseEntity.ok(hold);
    }

    @DeleteMapping("/{id}/hold")
    public ResponseEntity<?> releaseHold(@PathVariable Long id,
                                         Authentication authentication) {
        seatHoldService.releaseExistingUserHold(id, authentication.getName());
        return ResponseEntity.ok(Map.of("message", "Seat hold released"));
    }

    @PostMapping("/{id}/waitlist")
    public ResponseEntity<WaitlistEntry> joinWaitlist(@PathVariable Long id,
                                                      @RequestParam(defaultValue = "1") Integer seats,
                                                      Authentication authentication) {
        if (!eventRepository.existsById(id)) {
            throw new ResourceNotFoundException("Event not found");
        }
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (waitlistRepository.existsByEventIdAndUserEmailAndPromotedFalse(id, user.getEmail())) {
            throw new BadRequestException("You are already on the waitlist for this event");
        }

        WaitlistEntry entry = waitlistRepository.save(WaitlistEntry.builder()
                .eventId(id)
                .userEmail(user.getEmail())
                .userName(user.getName())
                .requestedSeats(seats)
                .promoted(false)
                .joinedAt(LocalDateTime.now())
                .build());

        return new ResponseEntity<>(entry, HttpStatus.CREATED);
    }

    @GetMapping("/{id}/reviews")
    public ResponseEntity<?> getEventReviews(
            @PathVariable Long id,
            Authentication authentication) {

        String userEmail = authentication != null
                ? authentication.getName()
                : null;

        return ResponseEntity.ok(
                reviewService.getEventReviews(id, userEmail)
        );
    }

    @PostMapping("/{id}/reviews")
    public ResponseEntity<?> postEventReview(@PathVariable Long id,
                                             @RequestBody Map<String, Object> body,
                                             Authentication authentication) {
        Integer rating = Integer.parseInt(body.get("rating").toString());
        String comment = body.get("comment") != null ? body.get("comment").toString() : "";
        return new ResponseEntity<>(reviewService.addReview(id, rating, comment, authentication.getName()), HttpStatus.CREATED);
    }
}