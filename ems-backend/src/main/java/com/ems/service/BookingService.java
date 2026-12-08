package com.ems.service;

import com.ems.dto.BookingRequest;
import com.ems.dto.BookingResponse;
import com.ems.entity.*;
import com.ems.event.BookingConfirmedEvent;
import com.ems.exception.BadRequestException;
import com.ems.exception.ResourceNotFoundException;
import com.ems.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final TicketTierRepository tierRepository;
    private final SeatHoldRepository seatHoldRepository;
    private final WaitlistRepository waitlistRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final NotificationRepository notificationRepository;
    private final PromoCodeService promoCodeService;
    private final PromoCodeRepository promoCodeRepository;
    private final SeatHoldService seatHoldService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public BookingResponse createBooking(BookingRequest request, String userEmail, String idempotencyKey) {
    	// 1. Idempotency Guard: verify ownership before returning an existing booking
    	if (idempotencyKey != null && !idempotencyKey.isBlank()) {

    	    Optional<PaymentTransaction> existingTx =
    	            paymentTransactionRepository.findByIdempotencyKey(idempotencyKey.trim());

    	    if (existingTx.isPresent()) {

    	        PaymentTransaction transaction = existingTx.get();

    	        // Prevent another user from reusing this idempotency key
    	        if (!transaction.getUserEmail().equalsIgnoreCase(userEmail)) {
    	            throw new AccessDeniedException(
    	                    "This idempotency key belongs to another user"
    	            );
    	        }

    	        if (transaction.getBookingId() != null) {
    	            Booking existingBooking = bookingRepository.findById(transaction.getBookingId())
    	                    .orElseThrow(() ->
    	                            new ResourceNotFoundException("Existing booking not found"));

    	            return mapToResponse(existingBooking);
    	        }
    	    }
    	}

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Event event = eventRepository.findById(request.getEventId())
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));

        if (event.getStatus() != EventStatus.UPCOMING) {
            throw new BadRequestException("Cannot book tickets for a cancelled or completed event");
        }

        // 2. Resolve Tier Pricing & Name
        BigDecimal unitPrice = event.getTicketPrice();
        String tierName = "Standard Pass";
        TicketTier selectedTier = null;

        if (request.getTierId() != null) {
            selectedTier = tierRepository.findById(request.getTierId())
                    .orElseThrow(() -> new ResourceNotFoundException("Selected ticket tier not found"));
            if (!selectedTier.getEvent().getId().equals(event.getId())) {
                throw new BadRequestException("Ticket tier does not belong to this event");
            }
            unitPrice = selectedTier.getPrice();
            tierName = selectedTier.getName();
        }

        // 3. Reconcile active SeatHold (if user held seats at checkout) or deduct directly
        Optional<SeatHold> activeHold = seatHoldRepository.findByEventIdAndUserEmail(event.getId(), userEmail);
        if (activeHold.isPresent()) {
            SeatHold hold = activeHold.get();
            int delta = request.getSeatCount() - hold.getSeatCount();

            if (delta > 0) {
                if (event.getAvailableSeats() < delta) {
                    throw new BadRequestException("Not enough seats available. Remaining: " + event.getAvailableSeats());
                }
                event.setAvailableSeats(event.getAvailableSeats() - delta);
                if (selectedTier != null) {
                    if (selectedTier.getAvailableSeats() < delta) {
                        throw new BadRequestException("Not enough seats in tier: " + tierName);
                    }
                    selectedTier.setAvailableSeats(selectedTier.getAvailableSeats() - delta);
                    tierRepository.save(selectedTier);
                }
            } else if (delta < 0) {
                event.setAvailableSeats(event.getAvailableSeats() + Math.abs(delta));
                if (selectedTier != null) {
                    selectedTier.setAvailableSeats(selectedTier.getAvailableSeats() + Math.abs(delta));
                    tierRepository.save(selectedTier);
                }
            }
            seatHoldRepository.delete(hold);
        } else {
            if (event.getAvailableSeats() < request.getSeatCount()) {
                throw new BadRequestException("Not enough seats available. Remaining: " + event.getAvailableSeats());
            }
            if (selectedTier != null) {
                if (selectedTier.getAvailableSeats() < request.getSeatCount()) {
                    throw new BadRequestException("Not enough seats available in " + tierName);
                }
                selectedTier.setAvailableSeats(selectedTier.getAvailableSeats() - request.getSeatCount());
                tierRepository.save(selectedTier);
            }
            event.setAvailableSeats(event.getAvailableSeats() - request.getSeatCount());
        }

        eventRepository.save(event);

        // 4. Calculate total & apply optional promo code
        BigDecimal totalAmount = unitPrice.multiply(BigDecimal.valueOf(request.getSeatCount()));

        if (request.getPromoCode() != null && !request.getPromoCode().isBlank()) {
            PromoCode promo = promoCodeService.validatePromo(request.getPromoCode());
            BigDecimal discount = totalAmount
                    .multiply(BigDecimal.valueOf(promo.getDiscountPercent()))
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            totalAmount = totalAmount.subtract(discount).max(BigDecimal.ZERO);
            promo.setUsedCount(promo.getUsedCount() + 1);
            promoCodeRepository.save(promo);
        }

        String reference = "EMS-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String gatewayPaymentId = "pay_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();

        Booking booking = Booking.builder()
                .bookingReference(reference)
                .user(user)
                .event(event)
                .seatCount(request.getSeatCount())
                .totalAmount(totalAmount)
                .tierName(tierName)
                .paymentId(gatewayPaymentId)
                .status(BookingStatus.CONFIRMED)
                .build();

        Booking saved = bookingRepository.save(booking);

        // 5. Record Payment Transaction Ledger
        String resolvedKey = (idempotencyKey != null && !idempotencyKey.isBlank())
                ? idempotencyKey.trim()
                : UUID.randomUUID().toString();

        paymentTransactionRepository.save(PaymentTransaction.builder()
                .idempotencyKey(resolvedKey)
                .gatewayPaymentId(gatewayPaymentId)
                .bookingId(saved.getId())
                .userEmail(user.getEmail())
                .amount(totalAmount)
                .status("CAPTURED")
                .createdAt(LocalDateTime.now())
                .build());

        // 6. Broadcast live inventory update over WebSocket & dispatch async confirmation
        seatHoldService.broadcastSeatCount(event);

        eventPublisher.publishEvent(new BookingConfirmedEvent(
                user.getEmail(),
                user.getName(),
                event.getTitle(),
                saved.getBookingReference(),
                saved.getSeatCount(),
                saved.getTotalAmount()
        ));

        return mapToResponse(saved);
    }

    public List<BookingResponse> getMyBookings(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return bookingRepository.findByUserIdOrderByBookedAtDesc(user.getId())
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    public Booking getBookingForUser(Long bookingId, String userEmail) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        if (!booking.getUser().getEmail().equals(userEmail)) {
            throw new AccessDeniedException("You can only access your own tickets");
        }
        return booking;
    }

    @Transactional
    public BookingResponse cancelBooking(Long bookingId, String userEmail) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (!booking.getUser().getEmail().equals(userEmail)) {
            throw new AccessDeniedException("You can only cancel your own bookings");
        }

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BadRequestException("Booking is already cancelled");
        }

        booking.setStatus(BookingStatus.CANCELLED);

        // Restore seats back to the event & matching tier
        Event event = booking.getEvent();
        event.setAvailableSeats(event.getAvailableSeats() + booking.getSeatCount());
        if (booking.getTierName() != null && event.getTiers() != null) {
            event.getTiers().stream()
                    .filter(t -> t.getName().equalsIgnoreCase(booking.getTierName()))
                    .findFirst()
                    .ifPresent(tier -> {
                        tier.setAvailableSeats(tier.getAvailableSeats() + booking.getSeatCount());
                        tierRepository.save(tier);
                    });
        }
        eventRepository.save(event);

        // Mark payment transaction as REFUNDED
        paymentTransactionRepository.findByBookingId(booking.getId()).ifPresent(tx -> {
            tx.setStatus("REFUNDED");
            paymentTransactionRepository.save(tx);
        });

     // Auto-promote next FIFO attendee on the waitlist
        waitlistRepository.findFirstByEventIdAndPromotedFalseOrderByJoinedAtAsc(event.getId())
                .ifPresent(entry -> {
                    entry.setPromoted(true);
                    waitlistRepository.save(entry);
                    notificationRepository.save(Notification.builder()
                            .userEmail(entry.getUserEmail())
                            .title("Waitlist Spot Opened!")
                            .message("Seats just opened up for " + event.getTitle() + ". Book now before they fill up!")
                            .readFlag(false)
                            .createdAt(LocalDateTime.now())
                            .build());
                });
        seatHoldService.broadcastSeatCount(event);
        return mapToResponse(bookingRepository.save(booking));
    }

    private BookingResponse mapToResponse(Booking booking) {
        return BookingResponse.builder()
                .id(booking.getId())
                .bookingReference(booking.getBookingReference())
                .eventId(booking.getEvent().getId())
                .eventTitle(booking.getEvent().getTitle())
                .eventStartTime(booking.getEvent().getStartTime())
                .venueName(booking.getEvent().getVenue().getName())
                .attendeeName(booking.getUser().getName())
                .seatCount(booking.getSeatCount())
                .totalAmount(booking.getTotalAmount())
                .tierName(booking.getTierName())
                .paymentId(booking.getPaymentId())
                .status(booking.getStatus())
                .bookedAt(booking.getBookedAt())
                .build();
    }

    @Transactional
    public BookingResponse verifyAndCheckIn(String bookingReference, String organizerEmail) {
        Booking booking = bookingRepository.findByBookingReference(bookingReference.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Invalid ticket reference: " + bookingReference));

        User organizer = userRepository.findByEmail(organizerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Organizer not found"));

        if (!booking.getEvent().getOrganizer().getId().equals(organizer.getId())
                && organizer.getRole() != Role.ROLE_ADMIN) {
            throw new AccessDeniedException("You can only verify tickets for your own events");
        }

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BadRequestException("Ticket is CANCELLED and cannot be used for entry");
        }

        if (booking.getStatus() == BookingStatus.CHECKED_IN) {
            throw new BadRequestException("Ticket was already checked in!");
        }

        booking.setStatus(BookingStatus.CHECKED_IN);
        return mapToResponse(bookingRepository.save(booking));
    }

    public List<BookingResponse> getBookingsForEvent(Long eventId, String organizerEmail) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        User organizer = userRepository.findByEmail(organizerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Organizer not found"));

        if (!event.getOrganizer().getId().equals(organizer.getId()) && organizer.getRole() != Role.ROLE_ADMIN) {
            throw new AccessDeniedException("You can only view attendees for your own events");
        }
        return bookingRepository.findByEventIdOrderByIdDesc(eventId)
                .stream().map(this::mapToResponse).toList();
    }
    
    @Transactional
    public void deleteBooking(Long bookingId, String userEmail) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (!booking.getUser().getEmail().equals(userEmail)) {
            throw new AccessDeniedException("You can only delete your own bookings");
        }

        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            throw new BadRequestException("Active confirmed bookings must be cancelled before deleting");
        }

        bookingRepository.delete(booking);
    }
}