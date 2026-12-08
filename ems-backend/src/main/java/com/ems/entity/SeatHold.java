package com.ems.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "seat_holds")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SeatHold {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long eventId;

    private Long tierId;

    @Column(nullable = false)
    private String userEmail;

    @Column(nullable = false)
    private Integer seatCount;

    @Column(nullable = false)
    private LocalDateTime expiresAt;
}