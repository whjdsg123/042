package com.lab.reservation.service;

import com.lab.reservation.dto.CalendarEventDTO;
import com.lab.reservation.dto.CalendarViewDTO;
import com.lab.reservation.dto.TimeSlotDTO;
import com.lab.reservation.entity.Instrument;
import com.lab.reservation.entity.Reservation;
import com.lab.reservation.repository.InstrumentRepository;
import com.lab.reservation.repository.ReservationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

@Service
public class CalendarService {

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private InstrumentRepository instrumentRepository;

    @Autowired
    private ReservationRuleService reservationRuleService;

    public CalendarViewDTO getWeekView(int year, int week) {
        LocalDate startOfWeek = LocalDate.of(year, 1, 1)
                .with(TemporalAdjusters.firstInMonth(DayOfWeek.MONDAY))
                .plusWeeks(week - 1);
        LocalDate endOfWeek = startOfWeek.plusDays(6);

        return buildCalendarView(
                startOfWeek.atStartOfDay(),
                endOfWeek.plusDays(1).atStartOfDay(),
                "week"
        );
    }

    public CalendarViewDTO getMonthView(int year, int month) {
        LocalDate startOfMonth = LocalDate.of(year, month, 1);
        LocalDate endOfMonth = startOfMonth.with(TemporalAdjusters.lastDayOfMonth());

        return buildCalendarView(
                startOfMonth.atStartOfDay(),
                endOfMonth.plusDays(1).atStartOfDay(),
                "month"
        );
    }

    public CalendarViewDTO getDayView(LocalDate date) {
        return buildCalendarView(
                date.atStartOfDay(),
                date.plusDays(1).atStartOfDay(),
                "day"
        );
    }

    public CalendarViewDTO getCustomView(LocalDateTime start, LocalDateTime end) {
        return buildCalendarView(start, end, "custom");
    }

    public List<TimeSlotDTO> getAvailableTimeSlots(Long instrumentId, LocalDate date) {
        var rule = reservationRuleService.getCurrentRule();
        LocalTime workStart = rule.getWorkStartTime();
        LocalTime workEnd = rule.getWorkEndTime();
        int slotDuration = rule.getMinDurationMinutes();

        LocalDateTime dayStart = date.atTime(workStart);
        LocalDateTime dayEnd = date.atTime(workEnd);

        List<Reservation> reservations = reservationRepository.findByInstrumentId(instrumentId).stream()
                .filter(r -> isInDateRange(r, date))
                .filter(r -> r.getStatus() == Reservation.ReservationStatus.APPROVED ||
                        r.getStatus() == Reservation.ReservationStatus.PENDING ||
                        r.getStatus() == Reservation.ReservationStatus.CHECKED_IN)
                .sorted(Comparator.comparing(Reservation::getStartTime))
                .collect(Collectors.toList());

        List<TimeSlotDTO> slots = new ArrayList<>();
        LocalDateTime currentSlot = dayStart;

        int reservationIndex = 0;
        while (currentSlot.isBefore(dayEnd)) {
            LocalDateTime slotEnd = currentSlot.plusMinutes(slotDuration);
            if (slotEnd.isAfter(dayEnd)) {
                break;
            }

            boolean available = true;
            Long conflictReservationId = null;

            while (reservationIndex < reservations.size()) {
                Reservation r = reservations.get(reservationIndex);
                if (r.getEndTime().isBefore(currentSlot)) {
                    reservationIndex++;
                    continue;
                }
                if (r.getStartTime().isAfter(slotEnd)) {
                    break;
                }
                if (hasOverlap(currentSlot, slotEnd, r.getStartTime(), r.getEndTime())) {
                    available = false;
                    conflictReservationId = r.getId();
                    break;
                }
                reservationIndex++;
            }

            TimeSlotDTO slot = new TimeSlotDTO();
            slot.setStartTime(currentSlot);
            slot.setEndTime(slotEnd);
            slot.setAvailable(available);
            slot.setConflictReservationId(conflictReservationId);
            slots.add(slot);

            currentSlot = slotEnd;
        }

        return slots;
    }

    public Map<Long, List<TimeSlotDTO>> getInstrumentAvailability(LocalDate date, List<Long> instrumentIds) {
        Map<Long, List<TimeSlotDTO>> result = new LinkedHashMap<>();

        for (Long instrumentId : instrumentIds) {
            result.put(instrumentId, getAvailableTimeSlots(instrumentId, date));
        }

        return result;
    }

    public boolean checkTimeConflict(Long instrumentId, LocalDateTime startTime, LocalDateTime endTime) {
        List<Reservation> conflicting = reservationRepository.findConflictingReservations(
                instrumentId,
                startTime,
                endTime,
                Arrays.asList(
                        Reservation.ReservationStatus.PENDING,
                        Reservation.ReservationStatus.APPROVED,
                        Reservation.ReservationStatus.CHECKED_IN
                )
        );
        return !conflicting.isEmpty();
    }

    public List<CalendarEventDTO> getConflictingReservations(Long instrumentId, LocalDateTime startTime, LocalDateTime endTime) {
        List<Reservation> conflicting = reservationRepository.findConflictingReservations(
                instrumentId,
                startTime,
                endTime,
                Arrays.asList(
                        Reservation.ReservationStatus.PENDING,
                        Reservation.ReservationStatus.APPROVED,
                        Reservation.ReservationStatus.CHECKED_IN
                )
        );

        return conflicting.stream()
                .map(this::toCalendarEventDTO)
                .collect(Collectors.toList());
    }

    private CalendarViewDTO buildCalendarView(LocalDateTime start, LocalDateTime end, String viewType) {
        List<Reservation> reservations = reservationRepository.findByDateRange(start, end);

        CalendarViewDTO view = new CalendarViewDTO();
        view.setViewType(viewType);
        view.setStartDate(start);
        view.setEndDate(end);

        List<CalendarEventDTO> events = reservations.stream()
                .map(this::toCalendarEventDTO)
                .collect(Collectors.toList());
        view.setEvents(events);

        Map<Long, List<CalendarEventDTO>> eventsByInstrument = new LinkedHashMap<>();
        for (Reservation r : reservations) {
            Long instrumentId = r.getInstrument().getId();
            if (!eventsByInstrument.containsKey(instrumentId)) {
                eventsByInstrument.put(instrumentId, new ArrayList<>());
            }
            eventsByInstrument.get(instrumentId).add(toCalendarEventDTO(r));
        }
        view.setEventsByInstrument(eventsByInstrument);

        Map<LocalDate, List<CalendarEventDTO>> eventsByDate = new LinkedHashMap<>();
        LocalDate current = start.toLocalDate();
        LocalDate endDate = end.toLocalDate();

        while (!current.isAfter(endDate)) {
            eventsByDate.put(current, new ArrayList<>());
            current = current.plusDays(1);
        }

        for (Reservation r : reservations) {
            LocalDate date = r.getStartTime().toLocalDate();
            if (eventsByDate.containsKey(date)) {
                eventsByDate.get(date).add(toCalendarEventDTO(r));
            }
        }
        view.setEventsByDate(eventsByDate);

        return view;
    }

    private CalendarEventDTO toCalendarEventDTO(Reservation reservation) {
        CalendarEventDTO event = new CalendarEventDTO();
        event.setId(reservation.getId());
        event.setTitle(reservation.getInstrument().getName() + " - " + reservation.getStudent().getName());
        event.setInstrumentId(reservation.getInstrument().getId());
        event.setInstrumentName(reservation.getInstrument().getName());
        event.setStudentId(reservation.getStudent().getId());
        event.setStudentName(reservation.getStudent().getName());
        event.setStartTime(reservation.getStartTime());
        event.setEndTime(reservation.getEndTime());
        event.setStatus(reservation.getStatus().name());
        event.setColor(getEventColor(reservation.getStatus()));
        event.setAllDay(false);
        return event;
    }

    private String getEventColor(Reservation.ReservationStatus status) {
        switch (status) {
            case PENDING:
                return "#faad14";
            case APPROVED:
                return "#1890ff";
            case CHECKED_IN:
                return "#52c41a";
            case COMPLETED:
                return "#8c8c8c";
            case CANCELLED:
                return "#ff4d4f";
            case REJECTED:
                return "#ff4d4f";
            case EXPIRED:
                return "#bfbfbf";
            default:
                return "#1890ff";
        }
    }

    private boolean isInDateRange(Reservation r, LocalDate date) {
        LocalDate startDate = r.getStartTime().toLocalDate();
        LocalDate endDate = r.getEndTime().toLocalDate();
        return !date.isBefore(startDate) && !date.isAfter(endDate);
    }

    private boolean hasOverlap(LocalDateTime start1, LocalDateTime end1,
                                LocalDateTime start2, LocalDateTime end2) {
        return !end1.isBefore(start2) && !start1.isAfter(end2);
    }
}
