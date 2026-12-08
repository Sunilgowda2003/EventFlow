package com.ems.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class BookingRequest {

    @NotNull(message = "Event ID is required")
    private Long eventId;

    private Long tierId;

    @NotNull(message = "Seat count is required")
    @Min(value = 1, message = "You must book at least 1 seat")
    @Max(value = 10, message = "Maximum 10 seats allowed per booking")
    private Integer seatCount;

    private String promoCode;
}