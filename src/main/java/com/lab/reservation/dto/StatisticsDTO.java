package com.lab.reservation.dto;

import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class StatisticsDTO {
    private String period;
    private String startDate;
    private String endDate;

    private Long totalReservations;
    private Long completedReservations;
    private Long cancelledReservations;
    private Long expiredReservations;

    private Double totalUsageHours;
    private Double avgUsageHours;

    private List<InstrumentUsageDTO> instrumentUsage;
    private Map<String, Long> statusDistribution;
    private List<DailyUsageDTO> dailyUsage;
}

@Data
class InstrumentUsageDTO {
    private Long instrumentId;
    private String instrumentName;
    private String instrumentModel;
    private Long reservationCount;
    private Double usageHours;
    private Double usageRate;
}

@Data
class DailyUsageDTO {
    private String date;
    private Long reservationCount;
    private Double usageHours;
}
