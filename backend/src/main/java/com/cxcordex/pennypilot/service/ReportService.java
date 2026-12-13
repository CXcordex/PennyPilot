package com.cxcordex.pennypilot.service;

import com.cxcordex.pennypilot.dto.response.ApiMessageResponse;
import com.cxcordex.pennypilot.dto.response.TransactionResponse;
import com.cxcordex.pennypilot.entity.UserEntity;
import com.cxcordex.pennypilot.enums.CategoryType;
import com.cxcordex.pennypilot.enums.ReportType;
import com.cxcordex.pennypilot.exception.ForbiddenOperationException;
import com.cxcordex.pennypilot.exception.ResourceNotFoundException;
import com.cxcordex.pennypilot.repository.UserRepository;
import com.cxcordex.pennypilot.security.RateLimiterService;
import com.cxcordex.pennypilot.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ReportService {

    private static final Duration EMAIL_REPORT_WINDOW = Duration.ofMinutes(15);

    private final TransactionService transactionService;
    private final ExcelReportService excelReportService;
    private final EmailService emailService;
    private final UserRepository userRepository;
    private final RateLimiterService rateLimiterService;
    private final SecurityUtils securityUtils;

    @Value("${app.security.require-email-verification-for-reports:true}")
    private boolean requireEmailVerification;

    @Transactional(readOnly = true)
    public GeneratedReport buildReport(
            ReportType reportType,
            LocalDate startDate,
            LocalDate endDate,
            Long categoryId,
            String keyword
    ) {
        Long userId = securityUtils.getCurrentUserId();
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        String txType = switch (reportType) {
            case INCOME -> "INCOME";
            case EXPENSE -> "EXPENSE";
            case COMBINED -> "ALL";
        };

        List<TransactionResponse> items = transactionService.getFilteredListForUser(
                userId, txType, startDate, endDate, categoryId, keyword, null, null, "date", "desc");

        byte[] bytes = excelReportService.generateWorkbook(reportType, user.getFullName(), items);
        String filename = switch (reportType) {
            case INCOME -> "pennypilot-income-report-" + LocalDate.now() + ".xlsx";
            case EXPENSE -> "pennypilot-expense-report-" + LocalDate.now() + ".xlsx";
            case COMBINED -> "pennypilot-financial-report-" + LocalDate.now() + ".xlsx";
        };
        return new GeneratedReport(filename, bytes, items);
    }

    @Transactional(readOnly = true)
    public ApiMessageResponse emailReport(
            ReportType reportType,
            LocalDate startDate,
            LocalDate endDate,
            Long categoryId,
            String keyword
    ) {
        Long userId = securityUtils.getCurrentUserId();
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        if (requireEmailVerification && !user.isEmailVerified()) {
            throw new ForbiddenOperationException(
                    "Please verify your email address before sending financial reports by email.");
        }

        rateLimiterService.checkLimit(
                "email-report",
                String.valueOf(userId),
                5,
                EMAIL_REPORT_WINDOW,
                "Email report rate limit reached (max 5 reports per 15 minutes). Please try again later."
        );

        GeneratedReport report = buildReport(reportType, startDate, endDate, categoryId, keyword);
        String title = switch (reportType) {
            case INCOME -> "Income Report";
            case EXPENSE -> "Expense Report";
            case COMBINED -> "Combined Financial Report";
        };

        String summaryHtml = buildSummaryHtml(reportType, report.transactions());
        emailService.sendReportEmail(
                user.getEmail(),
                user.getFullName(),
                title,
                summaryHtml,
                report.bytes(),
                report.filename()
        );

        return ApiMessageResponse.builder()
                .success(true)
                .message("Report sent successfully to " + user.getEmail() + ".")
                .build();
    }

    private String buildSummaryHtml(ReportType reportType, List<TransactionResponse> items) {
        BigDecimal totalIncome = items.stream()
                .filter(t -> t.getType() == CategoryType.INCOME)
                .map(TransactionResponse::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalExpense = items.stream()
                .filter(t -> t.getType() == CategoryType.EXPENSE)
                .map(TransactionResponse::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        NumberFormat inrFormat = NumberFormat.getCurrencyInstance(Locale.of("en", "IN"));
        StringBuilder sb = new StringBuilder();
        sb.append("<p style='margin:0 0 6px;'><strong>Records included:</strong> ").append(items.size()).append("</p>");
        if (reportType == ReportType.INCOME || reportType == ReportType.COMBINED) {
            sb.append("<p style='margin:0 0 6px;'><strong>Total Income:</strong> ")
                    .append(inrFormat.format(totalIncome)).append("</p>");
        }
        if (reportType == ReportType.EXPENSE || reportType == ReportType.COMBINED) {
            sb.append("<p style='margin:0 0 6px;'><strong>Total Expenditure:</strong> ")
                    .append(inrFormat.format(totalExpense)).append("</p>");
        }
        if (reportType == ReportType.COMBINED) {
            sb.append("<p style='margin:0;'><strong>Net Balance:</strong> ")
                    .append(inrFormat.format(totalIncome.subtract(totalExpense))).append("</p>");
        }
        return sb.toString();
    }

    public record GeneratedReport(String filename, byte[] bytes, List<TransactionResponse> transactions) {
    }
}
