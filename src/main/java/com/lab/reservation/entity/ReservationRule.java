package com.lab.reservation.entity;

import lombok.Data;
import javax.persistence.*;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@Entity
@Table(name = "reservation_rules")
public class ReservationRule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer minDurationMinutes;

    @Column(nullable = false)
    private Integer maxDurationMinutes;

    @Column(nullable = false)
    private Integer cancelBeforeHours;

    @Column(nullable = false)
    private Integer checkInBeforeMinutes;

    @Column(nullable = false)
    private LocalTime workStartTime;

    @Column(nullable = false)
    private LocalTime workEndTime;

    @Column(nullable = false)
    private Boolean allowWeekend = false;

    @Column(nullable = false)
    private Integer maxReservationsPerUser;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
