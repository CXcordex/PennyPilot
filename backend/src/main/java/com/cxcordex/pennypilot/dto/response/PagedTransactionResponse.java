package com.cxcordex.pennypilot.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
public class PagedTransactionResponse {
    private final List<TransactionResponse> items;
    private final int page;
    private final int size;
    private final long totalElements;
    private final int totalPages;
    private final BigDecimal totalIncome;
    private final BigDecimal totalExpense;
    private final BigDecimal netTotal;
}
