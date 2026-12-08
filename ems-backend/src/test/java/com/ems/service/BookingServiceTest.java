package com.ems.service;

import com.ems.dto.BookingRequest;
import com.ems.dto.BookingResponse;
import com.ems.entity.*;
import com.ems.exception.BadRequestException;
import com.ems.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private EventRepository eventRepository;
    @Mock private UserRepository userRepository;
    @Mock private TicketTierRepository tierRepository;
    @Mock private SeatHoldRepository seatHoldRepository;
    @Mock private WaitlistRepository waitlistRepository;
    @Mock private PaymentTransactionRepository paymentTransactionRepository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private PromoCodeService promoCodeService;
    @Mock private PromoCodeRepository promoCodeRepository;
    @Mock private SeatHoldService seatHoldService;
    @Mock private ApplicationEventPublisher eventPublisher;

    @InjectMocks private BookingService bookingService;

    private User organizer;
    private User attendee;
    private Event event;

    @BeforeEach
    void setUp() {
        organizer = new User();
        organizer.setId(1L);
        organizer.setName("Suni");
        organizer.setEmail("suni@ems.com");
        organizer.setRole(Role.ROLE_ORGANIZER);

        attendee = new User();
        attendee.setId(2L);
        attendee.setName("Rahul");
        attendee.setEmail("rahul@ems.com");
        attendee.setRole(Role.ROLE_ATTENDEE);

        Venue venue = new Venue();
        venue.setId(1L);
        venue.setName("BIEC");
        venue.setCity("Bengaluru");
        venue.setMaxCapacity(500);

        event = new Event();
        event.setId(10L);
        event.setTitle("Spring Boot Summit");
        event.setStartTime(LocalDateTime.now().plusDays(10));
        event.setEndTime(LocalDateTime.now().plusDays(10).plusHours(6));
        event.setTicketPrice(new BigDecimal("500.00"));
        event.setTotalSeats(100);
        event.setAvailableSeats(10);
        event.setStatus(EventStatus.UPCOMING);
        event.setVenue(venue);
        event.setOrganizer(organizer);
    }

    @Test
    void createBooking_DeductsSeatsAndGeneratesReference() {
        BookingRequest req = new BookingRequest();
        req.setEventId(10L);
        req.setSeatCount(3);

        when(paymentTransactionRepository.findByIdempotencyKey("idem-101")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("rahul@ems.com")).thenReturn(Optional.of(attendee));
        when(eventRepository.findById(10L)).thenReturn(Optional.of(event));
        when(seatHoldRepository.findByEventIdAndUserEmail(10L, "rahul@ems.com")).thenReturn(Optional.empty());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            b.setId(99L);
            return b;
        });

        BookingResponse response = bookingService.createBooking(req, "rahul@ems.com", "idem-101");

        assertEquals(7, event.getAvailableSeats());
        assertEquals(new BigDecimal("1500.00"), response.getTotalAmount());
        assertTrue(response.getBookingReference().startsWith("EMS-"));
        assertNotNull(response.getPaymentId());
    }

    @Test
    void createBooking_ReturnsExistingBookingForDuplicateIdempotencyKey() {
        Booking existing = Booking.builder()
                .id(55L)
                .bookingReference("EMS-IDEM5555")
                .event(event)
                .user(attendee)
                .seatCount(2)
                .totalAmount(new BigDecimal("1000.00"))
                .paymentId("pay_EXISTING123")
                .status(BookingStatus.CONFIRMED)
                .build();

        PaymentTransaction tx = PaymentTransaction.builder()
                .idempotencyKey("idem-dup")
                .bookingId(55L)
                .status("CAPTURED")
                .build();

        when(paymentTransactionRepository.findByIdempotencyKey("idem-dup")).thenReturn(Optional.of(tx));
        when(bookingRepository.findById(55L)).thenReturn(Optional.of(existing));

        BookingRequest req = new BookingRequest();
        req.setEventId(10L);
        req.setSeatCount(2);

        BookingResponse response = bookingService.createBooking(req, "rahul@ems.com", "idem-dup");

        assertEquals("EMS-IDEM5555", response.getBookingReference());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createBooking_ThrowsExceptionWhenSeatsInsufficient() {
        BookingRequest req = new BookingRequest();
        req.setEventId(10L);
        req.setSeatCount(15);

        when(userRepository.findByEmail("rahul@ems.com")).thenReturn(Optional.of(attendee));
        when(eventRepository.findById(10L)).thenReturn(Optional.of(event));
        when(seatHoldRepository.findByEventIdAndUserEmail(10L, "rahul@ems.com")).thenReturn(Optional.empty());

        assertThrows(BadRequestException.class,
                () -> bookingService.createBooking(req, "rahul@ems.com", null));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void verifyBooking_BlocksDuplicateCheckIn() {
        Booking booking = new Booking();
        booking.setId(5L);
        booking.setBookingReference("EMS-TEST1234");
        booking.setStatus(BookingStatus.CHECKED_IN);
        booking.setEvent(event);
        booking.setUser(attendee);

        when(bookingRepository.findByBookingReference("EMS-TEST1234")).thenReturn(Optional.of(booking));
        when(userRepository.findByEmail("suni@ems.com")).thenReturn(Optional.of(organizer));

        assertThrows(BadRequestException.class,
                () -> bookingService.verifyAndCheckIn("EMS-TEST1234", "suni@ems.com"));
    }
}