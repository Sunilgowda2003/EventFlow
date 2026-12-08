package com.ems.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventResponse {
    private Long id;
    private String title;
    private String description;
    private String category;
    private String imageUrl;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private BigDecimal ticketPrice;
    private Integer totalSeats;
    private Integer availableSeats;
    private String status;
    private Long venueId;
    private String venueName;
    private String venueAddress;
    private String venueCity;
    private String organizerName;
    private List<TierResponse> tiers;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TierResponse {
        private Long id;
        private String name;
        private BigDecimal price;
        private Integer totalSeats;
        private Integer availableSeats;
    }
}