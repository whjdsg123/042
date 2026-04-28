package com.lab.reservation.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ReportDTO {
    private Long id;
    private Long reservationId;
    private Long studentId;
    private String studentName;
    private String instrumentName;
    private String title;
    private String content;
    private String fileUrl;
    private String fileName;
    private Long fileSize;
    private String status;
    private String teacherComments;
    private Long reviewedById;
    private String reviewedByName;
    private LocalDateTime submittedAt;
    private LocalDateTime reviewedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
