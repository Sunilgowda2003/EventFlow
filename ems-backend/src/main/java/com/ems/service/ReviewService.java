package com.ems.service;

import com.ems.entity.*;
import com.ems.exception.BadRequestException;
import com.ems.exception.ResourceNotFoundException;
import com.ems.repository.BookingRepository;
import com.ems.repository.EventRepository;
import com.ems.repository.EventReviewRepository;
import com.ems.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final EventReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;

    @Transactional
    public EventReview addReview(Long eventId, Integer rating, String comment, String userEmail) {
        if (rating == null || rating < 1 || rating > 5) {
            throw new BadRequestException("Rating must be between 1 and 5 stars");
        }
        if (!eventRepository.existsById(eventId)) {
            throw new ResourceNotFoundException("Event not found");
        }
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        boolean attended = bookingRepository.existsByEventIdAndUserIdAndStatusIn(
                eventId, user.getId(), List.of(BookingStatus.CHECKED_IN, BookingStatus.CONFIRMED)
        );
        if (!attended) {
            throw new BadRequestException("Only verified ticket holders for this event can leave a review");
        }
        if (reviewRepository.existsByEventIdAndUserId(eventId, user.getId())) {
            throw new BadRequestException("You have already reviewed this event");
        }

        return reviewRepository.save(EventReview.builder()
                .eventId(eventId)
                .user(user)
                .rating(rating)
                .comment(comment != null ? comment.trim() : "")
                .build());
    }

    public Map<String, Object> getEventReviews(Long eventId, String userEmail) {
        List<EventReview> reviews =
                reviewRepository.findByEventIdOrderByCreatedAtDesc(eventId);

        Double avg = reviewRepository.findAverageRatingByEventId(eventId);

        var items = reviews.stream().map(r -> Map.<String, Object>of(
                "id", r.getId(),
                "reviewerName", r.getUser().getName(),
                "rating", r.getRating(),
                "comment", r.getComment() != null ? r.getComment() : "",
                "createdAt", r.getCreatedAt().toString()
        )).toList();

        boolean hasReviewed = false;

        if (userEmail != null && !userEmail.isBlank()) {
            hasReviewed = userRepository.findByEmail(userEmail)
                    .map(user -> reviewRepository.existsByEventIdAndUserId(
                            eventId, user.getId()
                    ))
                    .orElse(false);
        }

        return Map.of(
                "averageRating", Math.round(avg * 10.0) / 10.0,
                "totalReviews", reviews.size(),
                "reviews", items,
                "hasReviewed", hasReviewed
        );
    }
}