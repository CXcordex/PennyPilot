package com.cxcordex.pennypilot.service;

import com.cxcordex.pennypilot.dto.response.PagedTransactionResponse;
import com.cxcordex.pennypilot.dto.response.TransactionResponse;
import com.cxcordex.pennypilot.enums.CategoryType;
import com.cxcordex.pennypilot.exception.BadRequestException;
import com.cxcordex.pennypilot.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final IncomeService incomeService;
    private final ExpenseService expenseService;
    private final SecurityUtils securityUtils;

    @Transactional(readOnly = true)
    public PagedTransactionResponse filterTransactions(
            String type,
            LocalDate startDate,
            LocalDate endDate,
            Long categoryId,
            String keyword,
            BigDecimal minAmount,
            BigDecimal maxAmount,
            String sortBy,
            String sortDir,
            int page,
            int size
    ) {
        Long userId = securityUtils.getCurrentUserId();
        validateInputs(startDate, endDate, minAmount, maxAmount, page, size);

        List<TransactionResponse> combined = getFilteredListForUser(
                userId, type, startDate, endDate, categoryId, keyword, minAmount, maxAmount, sortBy, sortDir);

        BigDecimal totalIncome = combined.stream()
                .filter(t -> t.getType() == CategoryType.INCOME)
                .map(TransactionResponse::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalExpense = combined.stream()
                .filter(t -> t.getType() == CategoryType.EXPENSE)
                .map(TransactionResponse::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        int totalElements = combined.size();
        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / safeSize);

        int fromIndex = Math.min(safePage * safeSize, totalElements);
        int toIndex = Math.min(fromIndex + safeSize, totalElements);
        List<TransactionResponse> pageItems = combined.subList(fromIndex, toIndex);

        return PagedTransactionResponse.builder()
                .items(pageItems)
                .page(safePage)
                .size(safeSize)
                .totalElements(totalElements)
                .totalPages(totalPages)
                .totalIncome(totalIncome)
                .totalExpense(totalExpense)
                .netTotal(totalIncome.subtract(totalExpense))
                .build();
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getFilteredListForUser(
            Long userId,
            String type,
            LocalDate startDate,
            LocalDate endDate,
            Long categoryId,
            String keyword,
            BigDecimal minAmount,
            BigDecimal maxAmount,
            String sortBy,
            String sortDir
    ) {
        validateInputs(startDate, endDate, minAmount, maxAmount, 0, 10);

        String normalizedType = (type == null || type.isBlank()) ? "ALL" : type.trim().toUpperCase();
        if (!normalizedType.equals("ALL") && !normalizedType.equals("INCOME") && !normalizedType.equals("EXPENSE")) {
            throw new BadRequestException("Invalid transaction type. Allowed values: ALL, INCOME, EXPENSE.");
        }

        List<TransactionResponse> results = new ArrayList<>();
        if (normalizedType.equals("ALL") || normalizedType.equals("INCOME")) {
            results.addAll(incomeService.findMatchingForUser(
                    userId, keyword, categoryId, startDate, endDate, minAmount, maxAmount));
        }
        if (normalizedType.equals("ALL") || normalizedType.equals("EXPENSE")) {
            results.addAll(expenseService.findMatchingForUser(
                    userId, keyword, categoryId, startDate, endDate, minAmount, maxAmount));
        }

        results.sort(buildComparator(sortBy, sortDir));
        return results;
    }

    private Comparator<TransactionResponse> buildComparator(String sortBy, String sortDir) {
        String field = (sortBy == null || sortBy.isBlank()) ? "date" : sortBy.trim().toLowerCase();
        boolean asc = "asc".equalsIgnoreCase(sortDir);

        Comparator<TransactionResponse> comparator = switch (field) {
            case "amount" -> Comparator.comparing(TransactionResponse::getAmount);
            case "name" -> Comparator.comparing(t -> t.getName().toLowerCase());
            default -> Comparator.comparing(TransactionResponse::getDate)
                    .thenComparing(t -> t.getCreatedAt() != null ? t.getCreatedAt() : java.time.Instant.EPOCH);
        };

        return asc ? comparator : comparator.reversed();
    }

    private void validateInputs(
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal minAmount,
            BigDecimal maxAmount,
            int page,
            int size
    ) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BadRequestException("Start date cannot be after end date.");
        }
        if (minAmount != null && minAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Minimum amount cannot be negative.");
        }
        if (maxAmount != null && maxAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Maximum amount cannot be negative.");
        }
        if (minAmount != null && maxAmount != null && minAmount.compareTo(maxAmount) > 0) {
            throw new BadRequestException("Minimum amount cannot exceed maximum amount.");
        }
        if (page < 0 || size < 1) {
            throw new BadRequestException("Invalid pagination parameters.");
        }
    }
}
