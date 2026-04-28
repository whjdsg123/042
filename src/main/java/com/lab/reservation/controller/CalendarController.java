package com.lab.reservation.controller;

import com.lab.reservation.dto.CalendarEventDTO;
import com.lab.reservation.dto.CalendarViewDTO;
import com.lab.reservation.dto.TimeSlotDTO;
import com.lab.reservation.service.CalendarService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/calendar")
public class CalendarController {

    @Autowired
    private CalendarService calendarService;

    @GetMapping("/week")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<CalendarViewDTO> getWeekView(
            @RequestParam int year,
            @RequestParam int week) {
        CalendarViewDTO view = calendarService.getWeekView(year, week);
        return ResponseEntity.ok(view);
    }

    @GetMapping("/month")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<CalendarViewDTO> getMonthView(
            @RequestParam int year,
            @RequestParam int month) {
        CalendarViewDTO view = calendarService.getMonthView(year, month);
        return ResponseEntity.ok(view);
    }

    @GetMapping("/day")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<CalendarViewDTO> getDayView(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        CalendarViewDTO view = calendarService.getDayView(date);
        return ResponseEntity.ok(view);
    }

    @GetMapping("/custom")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<CalendarViewDTO> getCustomView(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {
        CalendarViewDTO view = calendarService.getCustomView(start, end);
        return ResponseEntity.ok(view);
    }

    @GetMapping("/instrument/{instrumentId}/slots")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> getAvailableTimeSlots(
            @PathVariable Long instrumentId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        try {
            List<TimeSlotDTO> slots = calendarService.getAvailableTimeSlots(instrumentId, date);
            return ResponseEntity.ok(slots);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("获取可用时间段失败: " + e.getMessage());
        }
    }

    @PostMapping("/instruments/slots")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<Map<Long, List<TimeSlotDTO>>> getInstrumentAvailability(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestBody List<Long> instrumentIds) {
        Map<Long, List<TimeSlotDTO>> result = calendarService.getInstrumentAvailability(date, instrumentIds);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/check-conflict")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> checkTimeConflict(
            @RequestParam Long instrumentId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime) {
        boolean hasConflict = calendarService.checkTimeConflict(instrumentId, startTime, endTime);

        Map<String, Object> result = new HashMap<>();
        result.put("hasConflict", hasConflict);

        if (hasConflict) {
            List<CalendarEventDTO> conflicts = calendarService.getConflictingReservations(instrumentId, startTime, endTime);
            result.put("conflicts", conflicts);
        }

        return ResponseEntity.ok(result);
    }

    @GetMapping("/conflicts")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> getConflictingReservations(
            @RequestParam Long instrumentId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime) {
        List<CalendarEventDTO> conflicts = calendarService.getConflictingReservations(instrumentId, startTime, endTime);
        return ResponseEntity.ok(conflicts);
    }
}
