package com.lab.reservation.controller;

import com.lab.reservation.dto.ReportDTO;
import com.lab.reservation.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ReportController {

    @Autowired
    private ReportService reportService;

    @GetMapping("/student/reports/my")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<List<ReportDTO>> getMyReports(@AuthenticationPrincipal String username) {
        List<ReportDTO> reports = reportService.getReportsByStudent(username);
        return ResponseEntity.ok(reports);
    }

    @GetMapping("/student/reports/reservation/{reservationId}")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> getReportByReservationId(@PathVariable Long reservationId) {
        try {
            ReportDTO report = reportService.getReportByReservationId(reservationId);
            return ResponseEntity.ok(report);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/student/reports/draft")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> createOrUpdateDraft(
            @AuthenticationPrincipal String username,
            @RequestParam Long reservationId,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String content,
            @RequestParam(required = false) MultipartFile file) {
        try {
            ReportDTO report = reportService.createOrUpdateDraft(username, reservationId, title, content, file);
            return ResponseEntity.ok(report);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/student/reports/{id}/submit")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> submitReport(
            @AuthenticationPrincipal String username,
            @PathVariable Long id) {
        try {
            ReportDTO report = reportService.submitReport(username, id);
            return ResponseEntity.ok(report);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/teacher/reports/pending")
    @PreAuthorize("hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<List<ReportDTO>> getPendingReports() {
        List<ReportDTO> reports = reportService.getPendingReports();
        return ResponseEntity.ok(reports);
    }

    @PostMapping("/teacher/reports/{id}/review")
    @PreAuthorize("hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> reviewReport(
            @AuthenticationPrincipal String username,
            @PathVariable Long id,
            @RequestBody ReviewRequest request) {
        try {
            ReportDTO report = reportService.reviewReport(id, username, request.getStatus(), request.getComments());
            return ResponseEntity.ok(report);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/admin/reports")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ReportDTO>> getAllReports() {
        List<ReportDTO> reports = reportService.getAllReports();
        return ResponseEntity.ok(reports);
    }

    @GetMapping("/admin/reports/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getReportById(@PathVariable Long id) {
        try {
            ReportDTO report = reportService.getReportById(id);
            return ResponseEntity.ok(report);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    public static class ReviewRequest {
        private String status;
        private String comments;

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public String getComments() {
            return comments;
        }

        public void setComments(String comments) {
            this.comments = comments;
        }
    }
}
