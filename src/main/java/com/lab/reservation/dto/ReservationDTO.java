package com.lab.reservation.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ReservationDTO {
    private Long id;
    private Long studentId;
    private String studentName;
    private String studentUsername;
    private Long instrumentId;
    private String instrumentName;
    private String instrumentModel;
    private String instrumentLocation;
    private Long approvedById;
    private String approvedByName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String status;
    private String purpose;
    private String approvalComments;
    private String checkInCode;
    private LocalDateTime checkedInAt;
    private LocalDateTime checkedOutAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
