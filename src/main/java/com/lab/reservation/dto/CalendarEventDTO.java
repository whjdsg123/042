package com.lab.reservation.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class CalendarEventDTO {
    private Long id;
    private String title;
    private Long instrumentId;
    private String instrumentName;
    private Long studentId;
    private String studentName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String status;
    private String color;
    private boolean allDay;
}
