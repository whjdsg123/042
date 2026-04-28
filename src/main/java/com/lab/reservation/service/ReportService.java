package com.lab.reservation.service;

import com.lab.reservation.dto.ReportDTO;
import com.lab.reservation.entity.Report;
import com.lab.reservation.entity.Reservation;
import com.lab.reservation.entity.User;
import com.lab.reservation.repository.ReportRepository;
import com.lab.reservation.repository.ReservationRepository;
import com.lab.reservation.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ReportService {

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private UserRepository userRepository;

    @Value("${file.upload.path}")
    private String uploadPath;

    public List<ReportDTO> getAllReports() {
        return reportRepository.findAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public ReportDTO getReportById(Long id) {
        Report report = reportRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("报告不存在"));
        return convertToDTO(report);
    }

    public ReportDTO getReportByReservationId(Long reservationId) {
        Report report = reportRepository.findByReservationId(reservationId)
                .orElseThrow(() -> new RuntimeException("该预约暂无报告"));
        return convertToDTO(report);
    }

    public List<ReportDTO> getReportsByStudent(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("用户不存在"));
        return reportRepository.findByStudentId(user.getId()).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public List<ReportDTO> getPendingReports() {
        return reportRepository.findByStatus(Report.ReportStatus.SUBMITTED).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public ReportDTO createOrUpdateDraft(String username, Long reservationId, String title, String content, MultipartFile file) {
        User student = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new RuntimeException("预约不存在"));

        if (!reservation.getStudent().getId().equals(student.getId())) {
            throw new RuntimeException("您没有权限编辑此报告");
        }

        if (reservation.getStatus() != Reservation.ReservationStatus.COMPLETED) {
            throw new RuntimeException("只有已完成的预约才能提交报告");
        }

        Optional<Report> existingReport = reportRepository.findByReservationId(reservationId);
        Report report;

        if (existingReport.isPresent()) {
            report = existingReport.get();
            if (report.getStatus() != Report.ReportStatus.DRAFT) {
                throw new RuntimeException("报告已提交，无法编辑");
            }
        } else {
            report = new Report();
            report.setReservation(reservation);
            report.setStudent(student);
            report.setStatus(Report.ReportStatus.DRAFT);
        }

        if (title != null) report.setTitle(title);
        if (content != null) report.setContent(content);

        if (file != null && !file.isEmpty()) {
            try {
                String savedFileName = saveFile(file);
                report.setFileUrl(savedFileName);
                report.setFileName(file.getOriginalFilename());
                report.setFileSize(file.getSize());
            } catch (IOException e) {
                throw new RuntimeException("文件上传失败: " + e.getMessage());
            }
        }

        report = reportRepository.save(report);
        return convertToDTO(report);
    }

    @Transactional
    public ReportDTO submitReport(String username, Long reportId) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new RuntimeException("报告不存在"));

        User student = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        if (!report.getStudent().getId().equals(student.getId())) {
            throw new RuntimeException("您没有权限提交此报告");
        }

        if (report.getStatus() != Report.ReportStatus.DRAFT) {
            throw new RuntimeException("报告已提交");
        }

        if (report.getTitle() == null || report.getTitle().isEmpty()) {
            throw new RuntimeException("报告标题不能为空");
        }

        report.setStatus(Report.ReportStatus.SUBMITTED);
        report.setSubmittedAt(LocalDateTime.now());

        report = reportRepository.save(report);
        return convertToDTO(report);
    }

    @Transactional
    public ReportDTO reviewReport(Long reportId, String teacherUsername, String status, String comments) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new RuntimeException("报告不存在"));

        User teacher = userRepository.findByUsername(teacherUsername)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        if (report.getStatus() != Report.ReportStatus.SUBMITTED && report.getStatus() != Report.ReportStatus.UNDER_REVIEW) {
            throw new RuntimeException("报告状态无法审核");
        }

        Report.ReportStatus newStatus;
        try {
            newStatus = Report.ReportStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("无效的审核状态");
        }

        report.setStatus(newStatus);
        report.setReviewedBy(teacher);
        report.setTeacherComments(comments);
        report.setReviewedAt(LocalDateTime.now());

        report = reportRepository.save(report);
        return convertToDTO(report);
    }

    private String saveFile(MultipartFile file) throws IOException {
        Path uploadDir = Paths.get(uploadPath);
        if (!Files.exists(uploadDir)) {
            Files.createDirectories(uploadDir);
        }

        String originalFileName = file.getOriginalFilename();
        String extension = originalFileName != null ?
                originalFileName.substring(originalFileName.lastIndexOf(".")) : "";
        String newFileName = UUID.randomUUID().toString() + extension;

        Path filePath = uploadDir.resolve(newFileName);
        Files.copy(file.getInputStream(), filePath);

        return newFileName;
    }

    private ReportDTO convertToDTO(Report report) {
        ReportDTO dto = new ReportDTO();
        dto.setId(report.getId());
        dto.setReservationId(report.getReservation().getId());
        dto.setStudentId(report.getStudent().getId());
        dto.setStudentName(report.getStudent().getName());
        dto.setInstrumentName(report.getReservation().getInstrument().getName());
        dto.setTitle(report.getTitle());
        dto.setContent(report.getContent());
        dto.setFileUrl(report.getFileUrl());
        dto.setFileName(report.getFileName());
        dto.setFileSize(report.getFileSize());
        dto.setStatus(report.getStatus().name());
        dto.setTeacherComments(report.getTeacherComments());

        if (report.getReviewedBy() != null) {
            dto.setReviewedById(report.getReviewedBy().getId());
            dto.setReviewedByName(report.getReviewedBy().getName());
        }

        dto.setSubmittedAt(report.getSubmittedAt());
        dto.setReviewedAt(report.getReviewedAt());
        dto.setCreatedAt(report.getCreatedAt());
        dto.setUpdatedAt(report.getUpdatedAt());

        return dto;
    }
}
