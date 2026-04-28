package com.lab.reservation.dto;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
public class CalendarViewDTO {
    private String viewType;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private List<CalendarEventDTO> events;
    private Map<Long, List<CalendarEventDTO>> eventsByInstrument;
    private Map<LocalDate, List<CalendarEventDTO>> eventsByDate;
}
