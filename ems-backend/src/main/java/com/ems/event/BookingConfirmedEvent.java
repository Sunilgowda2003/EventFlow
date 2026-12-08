package com.ems.event;

import java.math.BigDecimal;

public record BookingConfirmedEvent(
        String userEmail,
        String attendeeName,
        String eventTitle,
        String bookingReference,
        int seatCount,
        BigDecimal totalAmount
) {}