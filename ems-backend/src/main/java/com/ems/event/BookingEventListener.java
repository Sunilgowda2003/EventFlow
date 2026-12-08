package com.ems.event;

import com.ems.entity.Notification;
import com.ems.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class BookingEventListener {

    private final NotificationRepository notificationRepository;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleBookingConfirmed(BookingConfirmedEvent event) {
        log.info("Async Post-Commit Receipt Dispatch -> Ref: {}, User: {}", event.bookingReference(), event.userEmail());
        Notification notification = Notification.builder()
                .userEmail(event.userEmail())
                .title("Pass Confirmed: " + event.bookingReference())
                .message(event.seatCount() + " pass(es) reserved for " + event.eventTitle() + " (₹" + event.totalAmount() + ").")
                .readFlag(false)
                .createdAt(LocalDateTime.now())
                .build();
        notificationRepository.save(notification);
    }
}