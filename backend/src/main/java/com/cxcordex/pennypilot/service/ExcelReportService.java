package com.cxcordex.pennypilot.service;

import com.cxcordex.pennypilot.dto.response.TransactionResponse;
import com.cxcordex.pennypilot.enums.CategoryType;
import com.cxcordex.pennypilot.enums.ReportType;
import com.cxcordex.pennypilot.util.ExcelFormulaSanitizer;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ExcelReportService {

    private static final DateTimeFormatter TIMESTAMP_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'");

    public byte[] generateWorkbook(
            ReportType reportType,
            String ownerName,
            List<TransactionResponse> transactions
    ) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            String sheetName = switch (reportType) {
                case INCOME -> "Income Report";
                case EXPENSE -> "Expense Report";
                case COMBINED -> "Financial Report";
            };
            Sheet sheet = workbook.createSheet(sheetName);

            CellStyle titleStyle = createTitleStyle(workbook);
            CellStyle metaStyle = createMetaStyle(workbook);
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle textStyle = createTextStyle(workbook);
            CellStyle currencyStyle = createCurrencyStyle(workbook);
            CellStyle summaryLabelStyle = createSummaryLabelStyle(workbook);
            CellStyle summaryValueStyle = createSummaryValueStyle(workbook);

            // Row 0: PennyPilot Report Title
            Row titleRow = sheet.createRow(0);
            titleRow.setHeightInPoints(26);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("PennyPilot — " + sheetName);
            titleCell.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 6));

            // Row 1: Generation metadata
            Row metaRow = sheet.createRow(1);
            Cell metaCell = metaRow.createCell(0);
            String generatedAt = ZonedDateTime.now(ZoneOffset.UTC).format(TIMESTAMP_FMT);
            metaCell.setCellValue(ExcelFormulaSanitizer.sanitizeText(
                    "Account: " + ownerName + " | Generated: " + generatedAt + " | Records: " + transactions.size()));
            metaCell.setCellStyle(metaStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 6));

            // Row 3: Column headers
            Row headerRow = sheet.createRow(3);
            headerRow.setHeightInPoints(22);
            String[] columns = {"#", "Transaction Name", "Type", "Category", "Date", "Amount (INR)", "Description"};
            for (int i = 0; i < columns.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }

            BigDecimal totalIncome = BigDecimal.ZERO;
            BigDecimal totalExpense = BigDecimal.ZERO;
            int rowIdx = 4;
            int seq = 1;

            for (TransactionResponse tx : transactions) {
                Row row = sheet.createRow(rowIdx++);

                Cell c0 = row.createCell(0);
                c0.setCellValue(seq++);
                c0.setCellStyle(textStyle);

                Cell c1 = row.createCell(1, CellType.STRING);
                c1.setCellValue(ExcelFormulaSanitizer.sanitizeText(tx.getName()));
                c1.setCellStyle(textStyle);

                Cell c2 = row.createCell(2, CellType.STRING);
                c2.setCellValue(tx.getType().name());
                c2.setCellStyle(textStyle);

                Cell c3 = row.createCell(3, CellType.STRING);
                c3.setCellValue(ExcelFormulaSanitizer.sanitizeText(tx.getCategoryName()));
                c3.setCellStyle(textStyle);

                Cell c4 = row.createCell(4, CellType.STRING);
                c4.setCellValue(tx.getDate() != null ? tx.getDate().toString() : "");
                c4.setCellStyle(textStyle);

                Cell c5 = row.createCell(5, CellType.NUMERIC);
                c5.setCellValue(tx.getAmount().doubleValue());
                c5.setCellStyle(currencyStyle);

                Cell c6 = row.createCell(6, CellType.STRING);
                c6.setCellValue(ExcelFormulaSanitizer.sanitizeText(tx.getDescription()));
                c6.setCellStyle(textStyle);

                if (tx.getType() == CategoryType.INCOME) {
                    totalIncome = totalIncome.add(tx.getAmount());
                } else {
                    totalExpense = totalExpense.add(tx.getAmount());
                }
            }

            rowIdx += 1;
            if (reportType == ReportType.INCOME || reportType == ReportType.COMBINED) {
                rowIdx = writeSummaryRow(sheet, rowIdx, "Total Income", totalIncome, summaryLabelStyle, summaryValueStyle);
            }
            if (reportType == ReportType.EXPENSE || reportType == ReportType.COMBINED) {
                rowIdx = writeSummaryRow(sheet, rowIdx, "Total Expenditure", totalExpense, summaryLabelStyle, summaryValueStyle);
            }
            if (reportType == ReportType.COMBINED) {
                writeSummaryRow(sheet, rowIdx, "Net Balance", totalIncome.subtract(totalExpense), summaryLabelStyle, summaryValueStyle);
            }

            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
                int currentWidth = sheet.getColumnWidth(i);
                sheet.setColumnWidth(i, Math.min(Math.max(currentWidth + 1024, 3200), 14000));
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to generate Excel workbook", ex);
        }
    }

    private int writeSummaryRow(
            Sheet sheet,
            int rowIdx,
            String label,
            BigDecimal amount,
            CellStyle labelStyle,
            CellStyle valueStyle
    ) {
        Row row = sheet.createRow(rowIdx);
        Cell labelCell = row.createCell(4, CellType.STRING);
        labelCell.setCellValue(label);
        labelCell.setCellStyle(labelStyle);

        Cell valueCell = row.createCell(5, CellType.NUMERIC);
        valueCell.setCellValue(amount.doubleValue());
        valueCell.setCellStyle(valueStyle);
        return rowIdx + 1;
    }

    private CellStyle createTitleStyle(Workbook wb) {
        Font font = wb.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 14);
        font.setColor(IndexedColors.DARK_TEAL.getIndex());
        CellStyle style = wb.createCellStyle();
        style.setFont(font);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle createMetaStyle(Workbook wb) {
        Font font = wb.createFont();
        font.setItalic(true);
        font.setFontHeightInPoints((short) 10);
        font.setColor(IndexedColors.GREY_50_PERCENT.getIndex());
        CellStyle style = wb.createCellStyle();
        style.setFont(font);
        return style;
    }

    private CellStyle createHeaderStyle(Workbook wb) {
        Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        CellStyle style = wb.createCellStyle();
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.LEFT);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle createTextStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle createCurrencyStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        DataFormat format = wb.createDataFormat();
        style.setDataFormat(format.getFormat("₹#,##0.00"));
        style.setAlignment(HorizontalAlignment.RIGHT);
        return style;
    }

    private CellStyle createSummaryLabelStyle(Workbook wb) {
        Font font = wb.createFont();
        font.setBold(true);
        CellStyle style = wb.createCellStyle();
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.RIGHT);
        return style;
    }

    private CellStyle createSummaryValueStyle(Workbook wb) {
        Font font = wb.createFont();
        font.setBold(true);
        CellStyle style = wb.createCellStyle();
        style.setFont(font);
        DataFormat format = wb.createDataFormat();
        style.setDataFormat(format.getFormat("₹#,##0.00"));
        style.setAlignment(HorizontalAlignment.RIGHT);
        return style;
    }
}
