package com.lab.reservation.dto;

import lombok.Data;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class ReservationRuleDTO {
    private Long id;
    private Integer minDurationMinutes;
    private Integer maxDurationMinutes;
    private Integer cancelBeforeHours;
    private Integer checkInBeforeMinutes;
    private LocalTime workStartTime;
    private LocalTime workEndTime;
    private Boolean allowWeekend;
    private Integer maxReservationsPerUser;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
