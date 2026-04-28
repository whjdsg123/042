package com.lab.reservation.service;

import com.lab.reservation.dto.DailyUsageDTO;
import com.lab.reservation.dto.InstrumentUsageDTO;
import com.lab.reservation.dto.StatisticsDTO;
import com.lab.reservation.entity.Instrument;
import com.lab.reservation.entity.Reservation;
import com.lab.reservation.repository.InstrumentRepository;
import com.lab.reservation.repository.ReservationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class StatisticsService {

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private InstrumentRepository instrumentRepository;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public StatisticsDTO getWeeklyStatistics(int year, int week) {
        LocalDate startOfWeek = LocalDate.of(year, 1, 1)
                .with(TemporalAdjusters.firstInMonth(DayOfWeek.MONDAY))
                .plusWeeks(week - 1);
        LocalDate endOfWeek = startOfWeek.plusDays(6);

        return generateStatistics(
                startOfWeek.atStartOfDay(),
                endOfWeek.plusDays(1).atStartOfDay(),
                "weekly",
                year + "年第" + week + "周"
        );
    }

    public StatisticsDTO getMonthlyStatistics(int year, int month) {
        LocalDate startOfMonth = LocalDate.of(year, month, 1);
        LocalDate endOfMonth = startOfMonth.with(TemporalAdjusters.lastDayOfMonth());

        return generateStatistics(
                startOfMonth.atStartOfDay(),
                endOfMonth.plusDays(1).atStartOfDay(),
                "monthly",
                year + "年" + month + "月"
        );
    }

    public StatisticsDTO getCustomStatistics(LocalDateTime startDate, LocalDateTime endDate) {
        return generateStatistics(
                startDate,
                endDate,
                "custom",
                startDate.format(DATE_FORMATTER) + " 至 " + endDate.format(DATE_FORMATTER)
        );
    }

    private StatisticsDTO generateStatistics(LocalDateTime startDate, LocalDateTime endDate, String periodType, String periodName) {
        List<Reservation> reservations = reservationRepository.findByDateRange(startDate, endDate);

        StatisticsDTO stats = new StatisticsDTO();
        stats.setPeriod(periodName);
        stats.setStartDate(startDate.format(DATE_FORMATTER));
        stats.setEndDate(endDate.minusDays(1).format(DATE_FORMATTER));

        stats.setTotalReservations((long) reservations.size());
        stats.setCompletedReservations(countByStatus(reservations, Reservation.ReservationStatus.COMPLETED));
        stats.setCancelledReservations(countByStatus(reservations, Reservation.ReservationStatus.CANCELLED));
        stats.setExpiredReservations(countByStatus(reservations, Reservation.ReservationStatus.EXPIRED));

        double totalHours = calculateTotalUsageHours(reservations);
        stats.setTotalUsageHours(totalHours);
        stats.setAvgUsageHours(reservations.isEmpty() ? 0.0 : totalHours / reservations.size());

        stats.setInstrumentUsage(calculateInstrumentUsage(reservations, startDate, endDate));
        stats.setStatusDistribution(calculateStatusDistribution(reservations));
        stats.setDailyUsage(calculateDailyUsage(reservations, startDate, endDate));

        return stats;
    }

    private Long countByStatus(List<Reservation> reservations, Reservation.ReservationStatus status) {
        return reservations.stream()
                .filter(r -> r.getStatus() == status)
                .count();
    }

    private double calculateTotalUsageHours(List<Reservation> reservations) {
        return reservations.stream()
                .filter(r -> r.getStatus() == Reservation.ReservationStatus.COMPLETED ||
                        r.getStatus() == Reservation.ReservationStatus.CHECKED_IN)
                .mapToDouble(r -> {
                    LocalDateTime start = r.getCheckedInAt() != null ? r.getCheckedInAt() : r.getStartTime();
                    LocalDateTime end = r.getCheckedOutAt() != null ? r.getCheckedOutAt() : r.getEndTime();
                    return Duration.between(start, end).toMinutes() / 60.0;
                })
                .sum();
    }

    private List<InstrumentUsageDTO> calculateInstrumentUsage(List<Reservation> reservations, LocalDateTime startDate, LocalDateTime endDate) {
        Map<Long, List<Reservation>> instrumentReservations = reservations.stream()
                .collect(Collectors.groupingBy(r -> r.getInstrument().getId()));

        long totalPeriodMinutes = Duration.between(startDate, endDate).toMinutes();

        List<InstrumentUsageDTO> usageList = new ArrayList<>();

        for (Map.Entry<Long, List<Reservation>> entry : instrumentReservations.entrySet()) {
            List<Reservation> instReservations = entry.getValue();
            Instrument instrument = instReservations.get(0).getInstrument();

            InstrumentUsageDTO usage = new InstrumentUsageDTO();
            usage.setInstrumentId(instrument.getId());
            usage.setInstrumentName(instrument.getName());
            usage.setInstrumentModel(instrument.getModel());
            usage.setReservationCount((long) instReservations.size());

            double usageHours = instReservations.stream()
                    .filter(r -> r.getStatus() == Reservation.ReservationStatus.COMPLETED ||
                            r.getStatus() == Reservation.ReservationStatus.CHECKED_IN)
                    .mapToDouble(r -> {
                        LocalDateTime start = r.getCheckedInAt() != null ? r.getCheckedInAt() : r.getStartTime();
                        LocalDateTime end = r.getCheckedOutAt() != null ? r.getCheckedOutAt() : r.getEndTime();
                        return Duration.between(start, end).toMinutes() / 60.0;
                    })
                    .sum();
            usage.setUsageHours(usageHours);

            double usageRate = (usageHours * 60) / totalPeriodMinutes * 100;
            usage.setUsageRate(Math.min(usageRate, 100.0));

            usageList.add(usage);
        }

        usageList.sort((a, b) -> Double.compare(b.getUsageRate(), a.getUsageRate()));
        return usageList;
    }

    private Map<String, Long> calculateStatusDistribution(List<Reservation> reservations) {
        Map<String, Long> distribution = new LinkedHashMap<>();
        distribution.put("待审批", countByStatus(reservations, Reservation.ReservationStatus.PENDING));
        distribution.put("已批准", countByStatus(reservations, Reservation.ReservationStatus.APPROVED));
        distribution.put("已拒绝", countByStatus(reservations, Reservation.ReservationStatus.REJECTED));
        distribution.put("已签到", countByStatus(reservations, Reservation.ReservationStatus.CHECKED_IN));
        distribution.put("已完成", countByStatus(reservations, Reservation.ReservationStatus.COMPLETED));
        distribution.put("已取消", countByStatus(reservations, Reservation.ReservationStatus.CANCELLED));
        distribution.put("已过期", countByStatus(reservations, Reservation.ReservationStatus.EXPIRED));
        return distribution;
    }

    private List<DailyUsageDTO> calculateDailyUsage(List<Reservation> reservations, LocalDateTime startDate, LocalDateTime endDate) {
        Map<LocalDate, List<Reservation>> dailyReservations = reservations.stream()
                .collect(Collectors.groupingBy(r -> r.getStartTime().toLocalDate()));

        List<DailyUsageDTO> dailyUsageList = new ArrayList<>();

        LocalDate current = startDate.toLocalDate();
        LocalDate end = endDate.toLocalDate().minusDays(1);

        while (!current.isAfter(end)) {
            List<Reservation> dayReservations = dailyReservations.getOrDefault(current, new ArrayList<>());

            DailyUsageDTO dailyUsage = new DailyUsageDTO();
            dailyUsage.setDate(current.format(DATE_FORMATTER));
            dailyUsage.setReservationCount((long) dayReservations.size());

            double usageHours = dayReservations.stream()
                    .filter(r -> r.getStatus() == Reservation.ReservationStatus.COMPLETED ||
                            r.getStatus() == Reservation.ReservationStatus.CHECKED_IN)
                    .mapToDouble(r -> {
                        LocalDateTime start = r.getCheckedInAt() != null ? r.getCheckedInAt() : r.getStartTime();
                        LocalDateTime end = r.getCheckedOutAt() != null ? r.getCheckedOutAt() : r.getEndTime();
                        return Duration.between(start, end).toMinutes() / 60.0;
                    })
                    .sum();
            dailyUsage.setUsageHours(usageHours);

            dailyUsageList.add(dailyUsage);
            current = current.plusDays(1);
        }

        return dailyUsageList;
    }
}
