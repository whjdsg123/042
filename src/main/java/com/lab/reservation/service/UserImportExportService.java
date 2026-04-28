package com.lab.reservation.service;

import com.lab.reservation.dto.UserImportResultDTO;
import com.lab.reservation.entity.User;
import com.lab.reservation.repository.UserRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

@Service
public class UserImportExportService {

    private static final Logger logger = LoggerFactory.getLogger(UserImportExportService.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public UserImportResultDTO importUsersFromExcel(MultipartFile file) throws IOException {
        UserImportResultDTO result = new UserImportResultDTO();
        List<UserImportResultDTO.ImportError> errors = new ArrayList<>();
        int successCount = 0;

        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);

            Row headerRow = sheet.getRow(0);
            if (headerRow == null) {
                result.setSuccess(false);
                result.setMessage("Excel 文件格式不正确，缺少表头");
                return result;
            }

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                try {
                    User user = parseUserFromRow(row, i);
                    if (user != null) {
                        if (userRepository.existsByUsername(user.getUsername())) {
                            errors.add(new UserImportResultDTO.ImportError(i + 1, "用户名 " + user.getUsername() + " 已存在"));
                            continue;
                        }
                        if (userRepository.existsByEmail(user.getEmail())) {
                            errors.add(new UserImportResultDTO.ImportError(i + 1, "邮箱 " + user.getEmail() + " 已存在"));
                            continue;
                        }

                        userRepository.save(user);
                        successCount++;
                    }
                } catch (Exception e) {
                    errors.add(new UserImportResultDTO.ImportError(i + 1, e.getMessage()));
                    logger.error("导入第 {} 行失败", i + 1, e);
                }
            }
        }

        result.setSuccess(true);
        result.setMessage("导入完成");
        result.setSuccessCount(successCount);
        result.setErrorCount(errors.size());
        result.setErrors(errors);

        return result;
    }

    public UserImportResultDTO importUsersFromCSV(MultipartFile file) throws IOException {
        UserImportResultDTO result = new UserImportResultDTO();
        List<UserImportResultDTO.ImportError> errors = new ArrayList<>();
        int successCount = 0;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), "UTF-8"))) {

            String line;
            int lineNum = 0;

            while ((line = reader.readLine()) != null) {
                lineNum++;
                if (lineNum == 1) continue;

                String[] values = line.split(",");
                if (values.length < 4) {
                    errors.add(new UserImportResultDTO.ImportError(lineNum, "数据格式不正确，至少需要4列"));
                    continue;
                }

                try {
                    User user = parseUserFromCSV(values);
                    if (user != null) {
                        if (userRepository.existsByUsername(user.getUsername())) {
                            errors.add(new UserImportResultDTO.ImportError(lineNum, "用户名 " + user.getUsername() + " 已存在"));
                            continue;
                        }
                        if (userRepository.existsByEmail(user.getEmail())) {
                            errors.add(new UserImportResultDTO.ImportError(lineNum, "邮箱 " + user.getEmail() + " 已存在"));
                            continue;
                        }

                        userRepository.save(user);
                        successCount++;
                    }
                } catch (Exception e) {
                    errors.add(new UserImportResultDTO.ImportError(lineNum, e.getMessage()));
                    logger.error("导入第 {} 行失败", lineNum, e);
                }
            }
        }

        result.setSuccess(true);
        result.setMessage("导入完成");
        result.setSuccessCount(successCount);
        result.setErrorCount(errors.size());
        result.setErrors(errors);

        return result;
    }

    public byte[] exportUsersToExcel() throws IOException {
        List<User> users = userRepository.findAll();

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("用户列表");

            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dataStyle = createDataStyle(workbook);

            String[] headers = {"ID", "用户名", "姓名", "邮箱", "电话", "角色", "状态", "创建时间", "最后登录时间"};
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowNum = 1;
            for (User user : users) {
                Row row = sheet.createRow(rowNum++);
                populateUserRow(row, user, dataStyle);
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            workbook.write(baos);
            return baos.toByteArray();
        }
    }

    public byte[] exportUsersToCSV() throws IOException {
        List<User> users = userRepository.findAll();
        StringBuilder sb = new StringBuilder();

        sb.append("ID,用户名,姓名,邮箱,电话,角色,状态,创建时间,最后登录时间\n");

        for (User user : users) {
            sb.append(user.getId()).append(",");
            sb.append(escapeCSV(user.getUsername())).append(",");
            sb.append(escapeCSV(user.getName())).append(",");
            sb.append(escapeCSV(user.getEmail())).append(",");
            sb.append(escapeCSV(user.getPhone())).append(",");
            sb.append(user.getRole()).append(",");
            sb.append(user.getEnabled() ? "启用" : "禁用").append(",");
            sb.append(user.getCreatedAt()).append(",");
            sb.append(user.getLastLoginAt() != null ? user.getLastLoginAt() : "").append("\n");
        }

        return sb.toString().getBytes("UTF-8");
    }

    public byte[] getExcelTemplate() throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("用户导入模板");

            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle noteStyle = createNoteStyle(workbook);

            String[] headers = {"用户名*", "密码*", "姓名*", "邮箱*", "电话", "角色*", "状态"};
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            Row noteRow = sheet.createRow(1);
            Cell noteCell = noteRow.createCell(0);
            noteCell.setCellValue("说明：带*号为必填项，角色可选值：STUDENT(学生), TEACHER(教师), ADMIN(管理员)；状态可选值：true(启用), false(禁用)，默认为启用");
            noteCell.setCellStyle(noteStyle);

            Row sampleRow = sheet.createRow(2);
            sampleRow.createCell(0).setCellValue("student001");
            sampleRow.createCell(1).setCellValue("123456");
            sampleRow.createCell(2).setCellValue("张三");
            sampleRow.createCell(3).setCellValue("zhangsan@example.com");
            sampleRow.createCell(4).setCellValue("13800138001");
            sampleRow.createCell(5).setCellValue("STUDENT");
            sampleRow.createCell(6).setCellValue("true");

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            workbook.write(baos);
            return baos.toByteArray();
        }
    }

    private User parseUserFromRow(Row row, int rowNum) {
        String username = getStringCellValue(row.getCell(0));
        String password = getStringCellValue(row.getCell(1));
        String name = getStringCellValue(row.getCell(2));
        String email = getStringCellValue(row.getCell(3));
        String phone = getStringCellValue(row.getCell(4));
        String roleStr = getStringCellValue(row.getCell(5));
        String enabledStr = getStringCellValue(row.getCell(6));

        if (username == null || username.isEmpty()) {
            throw new RuntimeException("用户名不能为空");
        }
        if (password == null || password.isEmpty()) {
            throw new RuntimeException("密码不能为空");
        }
        if (name == null || name.isEmpty()) {
            throw new RuntimeException("姓名不能为空");
        }
        if (email == null || email.isEmpty()) {
            throw new RuntimeException("邮箱不能为空");
        }
        if (roleStr == null || roleStr.isEmpty()) {
            throw new RuntimeException("角色不能为空");
        }

        User.Role role;
        try {
            role = User.Role.valueOf(roleStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("无效的角色值: " + roleStr + "，有效值：STUDENT, TEACHER, ADMIN");
        }

        boolean enabled = true;
        if (enabledStr != null && !enabledStr.isEmpty()) {
            enabled = Boolean.parseBoolean(enabledStr);
        }

        User user = new User();
        user.setUsername(username.trim());
        user.setPassword(passwordEncoder.encode(password.trim()));
        user.setName(name.trim());
        user.setEmail(email.trim());
        user.setPhone(phone != null ? phone.trim() : null);
        user.setRole(role);
        user.setEnabled(enabled);

        return user;
    }

    private User parseUserFromCSV(String[] values) {
        String username = values.length > 0 ? values[0].trim() : null;
        String password = values.length > 1 ? values[1].trim() : null;
        String name = values.length > 2 ? values[2].trim() : null;
        String email = values.length > 3 ? values[3].trim() : null;
        String phone = values.length > 4 ? values[4].trim() : null;
        String roleStr = values.length > 5 ? values[5].trim() : null;
        String enabledStr = values.length > 6 ? values[6].trim() : null;

        if (username == null || username.isEmpty()) {
            throw new RuntimeException("用户名不能为空");
        }
        if (password == null || password.isEmpty()) {
            throw new RuntimeException("密码不能为空");
        }
        if (name == null || name.isEmpty()) {
            throw new RuntimeException("姓名不能为空");
        }
        if (email == null || email.isEmpty()) {
            throw new RuntimeException("邮箱不能为空");
        }
        if (roleStr == null || roleStr.isEmpty()) {
            throw new RuntimeException("角色不能为空");
        }

        User.Role role;
        try {
            role = User.Role.valueOf(roleStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("无效的角色值: " + roleStr + "，有效值：STUDENT, TEACHER, ADMIN");
        }

        boolean enabled = true;
        if (enabledStr != null && !enabledStr.isEmpty()) {
            enabled = Boolean.parseBoolean(enabledStr);
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setName(name);
        user.setEmail(email);
        user.setPhone(phone);
        user.setRole(role);
        user.setEnabled(enabled);

        return user;
    }

    private String getStringCellValue(Cell cell) {
        if (cell == null) return null;
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue().trim();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getLocalDateTimeCellValue().toString();
                }
                return String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            default:
                return null;
        }
    }

    private void populateUserRow(Row row, User user, CellStyle style) {
        row.createCell(0).setCellValue(user.getId());
        row.createCell(1).setCellValue(user.getUsername());
        row.createCell(2).setCellValue(user.getName());
        row.createCell(3).setCellValue(user.getEmail());
        row.createCell(4).setCellValue(user.getPhone() != null ? user.getPhone() : "");
        row.createCell(5).setCellValue(user.getRole().name());
        row.createCell(6).setCellValue(user.getEnabled() ? "启用" : "禁用");
        row.createCell(7).setCellValue(user.getCreatedAt() != null ? user.getCreatedAt().toString() : "");
        row.createCell(8).setCellValue(user.getLastLoginAt() != null ? user.getLastLoginAt().toString() : "");

        for (int i = 0; i < 9; i++) {
            row.getCell(i).setCellStyle(style);
        }
    }

    private String escapeCSV(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setAlignment(HorizontalAlignment.CENTER);

        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);

        return style;
    }

    private CellStyle createDataStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setAlignment(HorizontalAlignment.LEFT);
        return style;
    }

    private CellStyle createNoteStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setWrapText(true);

        Font font = workbook.createFont();
        font.setColor(IndexedColors.GREY_50_PERCENT.getIndex());
        font.setItalic(true);
        style.setFont(font);

        return style;
    }
}
