package com.cxcordex.pennypilot.controller;

import com.cxcordex.pennypilot.dto.response.ApiMessageResponse;
import com.cxcordex.pennypilot.enums.ReportType;
import com.cxcordex.pennypilot.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
@Tag(name = "Reports", description = "Excel XLSX export and email report delivery")
public class ReportController {

    private static final MediaType XLSX_MEDIA_TYPE = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ReportService reportService;

    @GetMapping("/income/download")
    @Operation(summary = "Download income report as XLSX")
    public ResponseEntity<byte[]> downloadIncomeReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword
    ) {
        return buildXlsxResponse(reportService.buildReport(ReportType.INCOME, startDate, endDate, categoryId, keyword));
    }

    @GetMapping("/expense/download")
    @Operation(summary = "Download expense report as XLSX")
    public ResponseEntity<byte[]> downloadExpenseReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword
    ) {
        return buildXlsxResponse(reportService.buildReport(ReportType.EXPENSE, startDate, endDate, categoryId, keyword));
    }

    @GetMapping("/combined/download")
    @Operation(summary = "Download combined financial report as XLSX")
    public ResponseEntity<byte[]> downloadCombinedReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword
    ) {
        return buildXlsxResponse(reportService.buildReport(ReportType.COMBINED, startDate, endDate, categoryId, keyword));
    }

    @PostMapping("/income/email")
    @Operation(summary = "Email income XLSX report to authenticated user's verified email")
    public ResponseEntity<ApiMessageResponse> emailIncomeReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword
    ) {
        return ResponseEntity.ok(reportService.emailReport(ReportType.INCOME, startDate, endDate, categoryId, keyword));
    }

    @PostMapping("/expense/email")
    @Operation(summary = "Email expense XLSX report to authenticated user's verified email")
    public ResponseEntity<ApiMessageResponse> emailExpenseReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword
    ) {
        return ResponseEntity.ok(reportService.emailReport(ReportType.EXPENSE, startDate, endDate, categoryId, keyword));
    }

    @PostMapping("/combined/email")
    @Operation(summary = "Email combined financial XLSX report to authenticated user's verified email")
    public ResponseEntity<ApiMessageResponse> emailCombinedReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword
    ) {
        return ResponseEntity.ok(reportService.emailReport(ReportType.COMBINED, startDate, endDate, categoryId, keyword));
    }

    private ResponseEntity<byte[]> buildXlsxResponse(ReportService.GeneratedReport report) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(XLSX_MEDIA_TYPE);
        headers.setContentDisposition(ContentDisposition.attachment().filename(report.filename()).build());
        return ResponseEntity.ok().headers(headers).body(report.bytes());
    }
}
