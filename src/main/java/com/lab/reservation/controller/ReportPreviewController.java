package com.lab.reservation.controller;

import com.lab.reservation.entity.Report;
import com.lab.reservation.repository.ReportRepository;
import com.lab.reservation.service.ReportPreviewService;
import com.lab.reservation.service.ReportPreviewService.PreviewResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/reports")
public class ReportPreviewController {

    @Autowired
    private ReportPreviewService reportPreviewService;

    @Autowired
    private ReportRepository reportRepository;

    @GetMapping("/{id}/preview")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> previewReport(@PathVariable Long id) {
        try {
            PreviewResult result = reportPreviewService.getPreview(id);

            if (result.isBinary()) {
                return ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(result.getMediaType()))
                        .body(result.getContent());
            } else {
                return ResponseEntity.ok()
                        .contentType(MediaType.TEXT_HTML)
                        .body(result.getHtmlContent());
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("预览失败: " + e.getMessage());
        }
    }

    @GetMapping("/{id}/download")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> downloadReport(@PathVariable Long id) {
        try {
            Report report = reportRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("报告不存在"));

            if (report.getFileUrl() == null || report.getFileUrl().isEmpty()) {
                return ResponseEntity.badRequest().body("报告无附件");
            }

            Resource resource = reportPreviewService.getFileForDownload(id);

            String fileName = report.getFileName();
            if (fileName == null || fileName.isEmpty()) {
                fileName = "report_" + id;
            }

            String encodedFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8)
                    .replace("+", "%20");

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename*=UTF-8''" + encodedFileName)
                    .body(resource);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("下载失败: " + e.getMessage());
        }
    }

    @GetMapping("/{id}/info")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> getReportInfo(@PathVariable Long id) {
        try {
            Report report = reportRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("报告不存在"));

            return ResponseEntity.ok(buildReportInfo(report));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    private java.util.Map<String, Object> buildReportInfo(Report report) {
        java.util.Map<String, Object> info = new java.util.HashMap<>();
        info.put("id", report.getId());
        info.put("reservationId", report.getReservation() != null ? report.getReservation().getId() : null);
        info.put("title", report.getTitle());
        info.put("fileName", report.getFileName());
        info.put("fileSize", report.getFileSize());
        info.put("status", report.getStatus() != null ? report.getStatus().name() : null);
        info.put("submittedAt", report.getSubmittedAt());
        info.put("hasContent", report.getContent() != null && !report.getContent().isEmpty());
        info.put("hasFile", report.getFileUrl() != null && !report.getFileUrl().isEmpty());

        if (report.getFileUrl() != null && !report.getFileUrl().isEmpty()) {
            String extension = getFileExtension(report.getFileName());
            info.put("fileType", extension);
            info.put("previewSupported", isPreviewSupported(extension));
        }

        return info;
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || fileName.lastIndexOf('.') == -1) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
    }

    private boolean isPreviewSupported(String extension) {
        String[] supported = {"pdf", "doc", "docx", "txt", "jpg", "jpeg", "png", "gif", "bmp", "webp", "svg", "csv", "html", "htm", "xml", "json", "md"};
        for (String ext : supported) {
            if (ext.equalsIgnoreCase(extension)) {
                return true;
            }
        }
        return false;
    }
}
