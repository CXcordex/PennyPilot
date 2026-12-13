package com.cxcordex.pennypilot.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
public class DashboardResponse {
    private final UserProfileResponse user;
    private final BigDecimal totalBalance;
    private final BigDecimal totalIncome;
    private final BigDecimal totalExpense;
    private final List<TransactionResponse> recentTransactions;
    private final List<TransactionResponse> recentIncomes;
    private final List<TransactionResponse> recentExpenses;
    private final List<TrendPointResponse> incomeTrend;
    private final List<TrendPointResponse> expenseTrend;
    private final List<TrendPointResponse> monthlyOverview;
    private final List<CategorySummaryResponse> expenseByCategory;
    private final List<CategorySummaryResponse> incomeByCategory;
}
