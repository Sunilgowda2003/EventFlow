package com.ems.service;

import com.ems.entity.Booking;
import com.ems.entity.BookingStatus;
import com.ems.entity.Notification;
import com.ems.repository.BookingRepository;
import com.ems.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CalendarService {

    private final BookingRepository bookingRepository;
    private final NotificationRepository notificationRepository;
    private final Set<Long> remindedBookingIds = new HashSet<>();

    private static final DateTimeFormatter ICS_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss");

    public String buildIcsFile(Booking booking) {
        String start = booking.getEvent().getStartTime().format(ICS_FORMAT);
        String end = booking.getEvent().getEndTime().format(ICS_FORMAT);
        String venue = booking.getEvent().getVenue().getName() + ", " + booking.getEvent().getVenue().getCity();
        String title = booking.getEvent().getTitle().replace(",", "\\,");
        String desc = ("Booking Ref: " + booking.getBookingReference() + " | Passes: " + booking.getSeatCount())
                .replace(",", "\\,");

        return "BEGIN:VCALENDAR\r\n" +
               "VERSION:2.0\r\n" +
               "PRODID:-//EventFlow EMS//EN\r\n" +
               "BEGIN:VEVENT\r\n" +
               "UID:" + booking.getBookingReference() + "@eventflow.local\r\n" +
               "DTSTAMP:" + LocalDateTime.now().format(ICS_FORMAT) + "\r\n" +
               "DTSTART:" + start + "\r\n" +
               "DTEND:" + end + "\r\n" +
               "SUMMARY:" + title + "\r\n" +
               "LOCATION:" + venue.replace(",", "\\,") + "\r\n" +
               "DESCRIPTION:" + desc + "\r\n" +
               "END:VEVENT\r\n" +
               "END:VCALENDAR\r\n";
    }

    // Runs every hour to notify attendees whose events start within the next 24 hours
    @Scheduled(fixedRate = 3600000)
    @Transactional
    public void sendUpcomingEventReminders() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime in24Hours = now.plusHours(24);

        List<Booking> allBookings = bookingRepository.findAll();
        for (Booking b : allBookings) {
            if (b.getStatus() == BookingStatus.CONFIRMED
                    && !remindedBookingIds.contains(b.getId())
                    && b.getEvent().getStartTime().isAfter(now)
                    && b.getEvent().getStartTime().isBefore(in24Hours)) {

                remindedBookingIds.add(b.getId());
                notificationRepository.save(Notification.builder()
                        .userEmail(b.getUser().getEmail())
                        .title("Event Reminder (Starts Soon!)")
                        .message(b.getEvent().getTitle() + " starts within 24 hours at " + b.getEvent().getVenue().getName() + ". Ref: " + b.getBookingReference())
                        .readFlag(false)
                        .createdAt(now)
                        .build());
            }
        }
    }
}