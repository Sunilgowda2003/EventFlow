package com.ems.controller;

import com.ems.dto.BookingRequest;
import com.ems.exception.BadRequestException;
import com.ems.dto.BookingResponse;
import com.ems.entity.Booking;
import com.ems.service.BookingService;
import com.ems.service.CalendarService;
import com.ems.service.PdfTicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;
    private final PdfTicketService pdfTicketService;
    private final CalendarService calendarService;

    @PostMapping
    public ResponseEntity<BookingResponse> bookTickets(
            @Valid @RequestBody BookingRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            Authentication authentication) {
        BookingResponse booking = bookingService.createBooking(request, authentication.getName(), idempotencyKey);
        return new ResponseEntity<>(booking, HttpStatus.CREATED);
    }

    @GetMapping("/my-bookings")
    public ResponseEntity<List<BookingResponse>> getMyBookings(Authentication authentication) {
        return ResponseEntity.ok(bookingService.getMyBookings(authentication.getName()));
    }

    @GetMapping(value = "/{id}/ticket.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> downloadPdfTicket(
            @PathVariable Long id,
            Authentication authentication) {

        Booking booking = bookingService.getBookingForUser(
                id, authentication.getName()
        );

        // Prevent PDF downloads for cancelled bookings
        if (booking.getStatus() == com.ems.entity.BookingStatus.CANCELLED) {
            throw new BadRequestException(
                    "This booking is cancelled. Ticket download is not allowed."
            );
        }

        byte[] pdfBytes = pdfTicketService.generateTicketPdf(booking);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=" + booking.getBookingReference() + ".pdf"
                )
                .body(pdfBytes);
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(@PathVariable Long id,
                                                         Authentication authentication) {
        return ResponseEntity.ok(bookingService.cancelBooking(id, authentication.getName()));
    }

    @PutMapping("/verify/{reference}")
    public ResponseEntity<BookingResponse> verifyTicket(@PathVariable String reference,
                                                        Authentication authentication) {
        return ResponseEntity.ok(bookingService.verifyAndCheckIn(reference, authentication.getName()));
    }

    @GetMapping("/event/{eventId}")
    public ResponseEntity<List<BookingResponse>> getEventAttendees(@PathVariable Long eventId,
                                                                   Authentication authentication) {
        return ResponseEntity.ok(bookingService.getBookingsForEvent(eventId, authentication.getName()));
    }

    @GetMapping(value = "/event/{eventId}/export", produces = "text/csv")
    public ResponseEntity<String> exportEventGuestsCsv(@PathVariable Long eventId,
                                                       Authentication authentication) {
        List<BookingResponse> bookings = bookingService.getBookingsForEvent(eventId, authentication.getName());
        StringBuilder csv = new StringBuilder("Booking Reference,Attendee Name,Tier,Seats,Amount Paid,Payment ID,Status\n");
        for (BookingResponse b : bookings) {
            csv.append(String.format("%s,\"%s\",\"%s\",%d,%.2f,%s,%s\n",
                    b.getBookingReference(),
                    b.getAttendeeName().replace("\"", "\"\""),
                    b.getTierName() != null ? b.getTierName().replace("\"", "\"\"") : "Standard Pass",
                    b.getSeatCount(),
                    b.getTotalAmount(),
                    b.getPaymentId() != null ? b.getPaymentId() : "N/A",
                    b.getStatus()));
        }
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=event-" + eventId + "-guests.csv")
                .body(csv.toString());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteBooking(@PathVariable Long id,
                                           Authentication authentication) {
        bookingService.deleteBooking(id, authentication.getName());
        return ResponseEntity.ok(Map.of("message", "Ticket removed from history"));
    }

    @GetMapping(value = "/{id}/calendar.ics", produces = "text/calendar")
    public ResponseEntity<String> downloadCalendarInvite(@PathVariable Long id,
                                                         Authentication authentication) {
        Booking booking = bookingService.getBookingForUser(id, authentication.getName());
        String icsContent = calendarService.buildIcsFile(booking);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + booking.getBookingReference() + ".ics")
                .body(icsContent);
    }
}