package com.lab.reservation.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class TimeSlotDTO {
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private boolean available;
    private Long conflictReservationId;
}
