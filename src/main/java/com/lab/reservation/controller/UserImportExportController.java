package com.lab.reservation.controller;

import com.lab.reservation.dto.UserImportResultDTO;
import com.lab.reservation.service.UserImportExportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/admin/users")
public class UserImportExportController {

    @Autowired
    private UserImportExportService userImportExportService;

    @GetMapping("/template/excel")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> downloadExcelTemplate() throws IOException {
        byte[] template = userImportExportService.getExcelTemplate();
        String fileName = URLEncoder.encode("用户导入模板.xlsx", StandardCharsets.UTF_8)
                .replace("+", "%20");

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + fileName)
                .body(template);
    }

    @PostMapping("/import/excel")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> importUsersFromExcel(@RequestParam("file") MultipartFile file) {
        try {
            UserImportResultDTO result = userImportExportService.importUsersFromExcel(file);
            return ResponseEntity.ok(result);
        } catch (IOException e) {
            return ResponseEntity.badRequest().body("文件读取失败: " + e.getMessage());
        }
    }

    @PostMapping("/import/csv")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> importUsersFromCSV(@RequestParam("file") MultipartFile file) {
        try {
            UserImportResultDTO result = userImportExportService.importUsersFromCSV(file);
            return ResponseEntity.ok(result);
        } catch (IOException e) {
            return ResponseEntity.badRequest().body("文件读取失败: " + e.getMessage());
        }
    }

    @GetMapping("/export/excel")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> exportUsersToExcel() throws IOException {
        byte[] excelData = userImportExportService.exportUsersToExcel();
        String fileName = URLEncoder.encode("用户列表.xlsx", StandardCharsets.UTF_8)
                .replace("+", "%20");

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + fileName)
                .body(excelData);
    }

    @GetMapping("/export/csv")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> exportUsersToCSV() throws IOException {
        byte[] csvData = userImportExportService.exportUsersToCSV();
        String fileName = URLEncoder.encode("用户列表.csv", StandardCharsets.UTF_8)
                .replace("+", "%20");

        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_PLAIN)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + fileName)
                .header(HttpHeaders.CONTENT_TYPE, "text/csv;charset=UTF-8")
                .body(csvData);
    }
}
