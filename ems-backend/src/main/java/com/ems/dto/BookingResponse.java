package com.ems.dto;

import com.ems.entity.BookingStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class BookingResponse {
    private Long id;
    private String bookingReference;
    private Long eventId;
    private String eventTitle;
    private LocalDateTime eventStartTime;
    private String venueName;
    private String attendeeName;
    private Integer seatCount;
    private BigDecimal totalAmount;
    private String tierName;
    private String paymentId;
    private BookingStatus status;
    private LocalDateTime bookedAt;
}