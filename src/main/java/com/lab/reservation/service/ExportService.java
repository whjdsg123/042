package com.lab.reservation.service;

import com.lab.reservation.dto.DailyUsageDTO;
import com.lab.reservation.dto.InstrumentUsageDTO;
import com.lab.reservation.dto.StatisticsDTO;
import com.lab.reservation.entity.ViolationRecord;
import com.lab.reservation.repository.ViolationRecordRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ExportService {

    @Autowired
    private ViolationRecordRepository violationRecordRepository;

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public byte[] exportStatisticsToExcel(StatisticsDTO stats) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dataStyle = createDataStyle(workbook);

            createSummarySheet(workbook, stats, headerStyle, dataStyle);
            createInstrumentUsageSheet(workbook, stats.getInstrumentUsage(), headerStyle, dataStyle);
            createDailyUsageSheet(workbook, stats.getDailyUsage(), headerStyle, dataStyle);

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            workbook.write(baos);
            return baos.toByteArray();
        }
    }

    public byte[] exportViolationsToExcel(LocalDateTime startDate, LocalDateTime endDate) throws IOException {
        List<ViolationRecord> violations = violationRecordRepository.findByDateRange(startDate, endDate);

        try (Workbook workbook = new XSSFWorkbook()) {
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dataStyle = createDataStyle(workbook);

            Sheet sheet = workbook.createSheet("违规记录");

            Row headerRow = sheet.createRow(0);
            String[] headers = {"ID", "用户", "预约ID", "违规类型", "描述", "状态", "违规时间", "创建时间"};
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowNum = 1;
            for (ViolationRecord violation : violations) {
                Row row = sheet.createRow(rowNum++);
                createViolationRow(row, violation, dataStyle);
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            workbook.write(baos);
            return baos.toByteArray();
        }
    }

    private void createSummarySheet(Workbook workbook, StatisticsDTO stats, CellStyle headerStyle, CellStyle dataStyle) {
        Sheet sheet = workbook.createSheet("统计概览");

        int rowNum = 0;

        Row titleRow = sheet.createRow(rowNum++);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("实验室仪器使用统计报告 - " + stats.getPeriod());
        CellStyle titleStyle = createTitleStyle(workbook);
        titleCell.setCellStyle(titleStyle);

        rowNum++;

        Row periodRow = sheet.createRow(rowNum++);
        periodRow.createCell(0).setCellValue("统计周期:");
        periodRow.createCell(1).setCellValue(stats.getStartDate() + " 至 " + stats.getEndDate());

        rowNum++;

        String[] summaryHeaders = {"指标", "数值"};
        Row summaryHeaderRow = sheet.createRow(rowNum++);
        for (int i = 0; i < summaryHeaders.length; i++) {
            Cell cell = summaryHeaderRow.createCell(i);
            cell.setCellValue(summaryHeaders[i]);
            cell.setCellStyle(headerStyle);
        }

        Object[][] summaryData = {
                {"总预约数", stats.getTotalReservations()},
                {"已完成预约", stats.getCompletedReservations()},
                {"已取消预约", stats.getCancelledReservations()},
                {"已过期预约", stats.getExpiredReservations()},
                {"总使用时长(小时)", String.format("%.2f", stats.getTotalUsageHours())},
                {"平均使用时长(小时)", String.format("%.2f", stats.getAvgUsageHours())}
        };

        for (Object[] data : summaryData) {
            Row row = sheet.createRow(rowNum++);
            Cell cell0 = row.createCell(0);
            cell0.setCellValue(data[0].toString());
            cell0.setCellStyle(dataStyle);

            Cell cell1 = row.createCell(1);
            cell1.setCellValue(data[1].toString());
            cell1.setCellStyle(dataStyle);
        }

        sheet.autoSizeColumn(0);
        sheet.autoSizeColumn(1);
    }

    private void createInstrumentUsageSheet(Workbook workbook, List<InstrumentUsageDTO> instrumentUsage, CellStyle headerStyle, CellStyle dataStyle) {
        Sheet sheet = workbook.createSheet("仪器使用率");

        int rowNum = 0;
        String[] headers = {"仪器ID", "仪器名称", "仪器型号", "预约次数", "使用时长(小时)", "使用率(%)"};

        Row headerRow = sheet.createRow(rowNum++);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        for (InstrumentUsageDTO usage : instrumentUsage) {
            Row row = sheet.createRow(rowNum++);
            Cell cell0 = row.createCell(0);
            cell0.setCellValue(usage.getInstrumentId());
            cell0.setCellStyle(dataStyle);

            Cell cell1 = row.createCell(1);
            cell1.setCellValue(usage.getInstrumentName());
            cell1.setCellStyle(dataStyle);

            Cell cell2 = row.createCell(2);
            cell2.setCellValue(usage.getInstrumentModel());
            cell2.setCellStyle(dataStyle);

            Cell cell3 = row.createCell(3);
            cell3.setCellValue(usage.getReservationCount());
            cell3.setCellStyle(dataStyle);

            Cell cell4 = row.createCell(4);
            cell4.setCellValue(String.format("%.2f", usage.getUsageHours()));
            cell4.setCellStyle(dataStyle);

            Cell cell5 = row.createCell(5);
            cell5.setCellValue(String.format("%.2f%%", usage.getUsageRate()));
            cell5.setCellStyle(dataStyle);
        }

        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private void createDailyUsageSheet(Workbook workbook, List<DailyUsageDTO> dailyUsage, CellStyle headerStyle, CellStyle dataStyle) {
        Sheet sheet = workbook.createSheet("每日使用情况");

        int rowNum = 0;
        String[] headers = {"日期", "预约次数", "使用时长(小时)"};

        Row headerRow = sheet.createRow(rowNum++);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        for (DailyUsageDTO usage : dailyUsage) {
            Row row = sheet.createRow(rowNum++);
            Cell cell0 = row.createCell(0);
            cell0.setCellValue(usage.getDate());
            cell0.setCellStyle(dataStyle);

            Cell cell1 = row.createCell(1);
            cell1.setCellValue(usage.getReservationCount());
            cell1.setCellStyle(dataStyle);

            Cell cell2 = row.createCell(2);
            cell2.setCellValue(String.format("%.2f", usage.getUsageHours()));
            cell2.setCellStyle(dataStyle);
        }

        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private void createViolationRow(Row row, ViolationRecord violation, CellStyle dataStyle) {
        Cell cell0 = row.createCell(0);
        cell0.setCellValue(violation.getId());
        cell0.setCellStyle(dataStyle);

        Cell cell1 = row.createCell(1);
        cell1.setCellValue(violation.getUser().getName());
        cell1.setCellStyle(dataStyle);

        Cell cell2 = row.createCell(2);
        cell2.setCellValue(violation.getReservation() != null ? violation.getReservation().getId() : "N/A");
        cell2.setCellStyle(dataStyle);

        Cell cell3 = row.createCell(3);
        cell3.setCellValue(violation.getViolationType().name());
        cell3.setCellStyle(dataStyle);

        Cell cell4 = row.createCell(4);
        cell4.setCellValue(violation.getDescription() != null ? violation.getDescription() : "");
        cell4.setCellStyle(dataStyle);

        Cell cell5 = row.createCell(5);
        cell5.setCellValue(violation.getStatus().name());
        cell5.setCellStyle(dataStyle);

        Cell cell6 = row.createCell(6);
        cell6.setCellValue(violation.getViolationTime() != null ? violation.getViolationTime().format(DATE_TIME_FORMATTER) : "");
        cell6.setCellStyle(dataStyle);

        Cell cell7 = row.createCell(7);
        cell7.setCellValue(violation.getCreatedAt() != null ? violation.getCreatedAt().format(DATE_TIME_FORMATTER) : "");
        cell7.setCellStyle(dataStyle);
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

    private CellStyle createTitleStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setAlignment(HorizontalAlignment.CENTER);

        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 14);
        style.setFont(font);

        return style;
    }
}
