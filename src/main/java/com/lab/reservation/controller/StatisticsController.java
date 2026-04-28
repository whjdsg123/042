package com.lab.reservation.controller;

import com.lab.reservation.dto.StatisticsDTO;
import com.lab.reservation.service.ExportService;
import com.lab.reservation.service.StatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/admin")
public class StatisticsController {

    @Autowired
    private StatisticsService statisticsService;

    @Autowired
    private ExportService exportService;

    @GetMapping("/statistics/weekly")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StatisticsDTO> getWeeklyStatistics(
            @RequestParam int year,
            @RequestParam int week) {
        StatisticsDTO stats = statisticsService.getWeeklyStatistics(year, week);
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/statistics/monthly")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StatisticsDTO> getMonthlyStatistics(
            @RequestParam int year,
            @RequestParam int month) {
        StatisticsDTO stats = statisticsService.getMonthlyStatistics(year, month);
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/statistics/custom")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StatisticsDTO> getCustomStatistics(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        StatisticsDTO stats = statisticsService.getCustomStatistics(startDate, endDate);
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/statistics/weekly/export")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> exportWeeklyStatistics(
            @RequestParam int year,
            @RequestParam int week) throws IOException {
        StatisticsDTO stats = statisticsService.getWeeklyStatistics(year, week);
        byte[] excelData = exportService.exportStatisticsToExcel(stats);

        String fileName = URLEncoder.encode("周统计报表_" + year + "年第" + week + "周.xlsx", StandardCharsets.UTF_8)
                .replace("+", "%20");

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + fileName)
                .body(excelData);
    }

    @GetMapping("/statistics/monthly/export")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> exportMonthlyStatistics(
            @RequestParam int year,
            @RequestParam int month) throws IOException {
        StatisticsDTO stats = statisticsService.getMonthlyStatistics(year, month);
        byte[] excelData = exportService.exportStatisticsToExcel(stats);

        String fileName = URLEncoder.encode("月统计报表_" + year + "年" + month + "月.xlsx", StandardCharsets.UTF_8)
                .replace("+", "%20");

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + fileName)
                .body(excelData);
    }

    @GetMapping("/violations/export")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> exportViolations(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) throws IOException {
        byte[] excelData = exportService.exportViolationsToExcel(startDate, endDate);

        String fileName = URLEncoder.encode("违规记录报表.xlsx", StandardCharsets.UTF_8)
                .replace("+", "%20");

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + fileName)
                .body(excelData);
    }
}
