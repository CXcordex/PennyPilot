package com.cxcordex.pennypilot.service;

import com.cxcordex.pennypilot.dto.response.*;
import com.cxcordex.pennypilot.entity.ExpenseEntity;
import com.cxcordex.pennypilot.entity.IncomeEntity;
import com.cxcordex.pennypilot.entity.UserEntity;
import com.cxcordex.pennypilot.exception.ResourceNotFoundException;
import com.cxcordex.pennypilot.mapper.EntityMapper;
import com.cxcordex.pennypilot.repository.ExpenseRepository;
import com.cxcordex.pennypilot.repository.IncomeRepository;
import com.cxcordex.pennypilot.repository.UserRepository;
import com.cxcordex.pennypilot.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final DateTimeFormatter DAY_LABEL_FMT = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH);
    private static final DateTimeFormatter MONTH_LABEL_FMT = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);

    private final UserRepository userRepository;
    private final IncomeRepository incomeRepository;
    private final ExpenseRepository expenseRepository;
    private final SecurityUtils securityUtils;
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public DashboardResponse getDashboardData() {
        Long userId = securityUtils.getCurrentUserId();
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        BigDecimal totalIncome = nonNull(incomeRepository.sumAmountByUserId(userId));
        BigDecimal totalExpense = nonNull(expenseRepository.sumAmountByUserId(userId));
        BigDecimal totalBalance = totalIncome.subtract(totalExpense);

        List<TransactionResponse> recentIncomes = incomeRepository.findTop5ByUserIdOrderByDateDescCreatedAtDesc(userId)
                .stream()
                .map(mapper::toIncomeResponse)
                .toList();

        List<TransactionResponse> recentExpenses = expenseRepository.findTop5ByUserIdOrderByDateDescCreatedAtDesc(userId)
                .stream()
                .map(mapper::toExpenseResponse)
                .toList();

        List<TransactionResponse> recentTransactions = Stream.concat(recentIncomes.stream(), recentExpenses.stream())
                .sorted(Comparator.comparing(TransactionResponse::getDate, Comparator.reverseOrder())
                        .thenComparing(t -> t.getCreatedAt() != null ? t.getCreatedAt() : Instant.EPOCH, Comparator.reverseOrder()))
                .limit(10)
                .toList();

        LocalDate today = LocalDate.now();
        LocalDate thirtyDaysAgo = today.minusDays(29);
        LocalDate sixMonthsStart = YearMonth.from(today).minusMonths(5).atDay(1);

        List<IncomeEntity> sixMonthIncomes = incomeRepository.findAllByUserIdAndDateBetweenOrderByDateAsc(
                userId, sixMonthsStart, today);
        List<ExpenseEntity> sixMonthExpenses = expenseRepository.findAllByUserIdAndDateBetweenOrderByDateAsc(
                userId, sixMonthsStart, today);

        List<TrendPointResponse> incomeTrend = buildDailyIncomeTrend(sixMonthIncomes, thirtyDaysAgo);
        List<TrendPointResponse> expenseTrend = buildDailyExpenseTrend(sixMonthExpenses, thirtyDaysAgo);
        List<TrendPointResponse> monthlyOverview = buildMonthlyOverview(sixMonthIncomes, sixMonthExpenses, today);

        List<CategorySummaryResponse> expenseByCategory = buildCategorySummaries(
                expenseRepository.sumByCategoryForUser(userId), totalExpense);
        List<CategorySummaryResponse> incomeByCategory = buildCategorySummaries(
                incomeRepository.sumByCategoryForUser(userId), totalIncome);

        return DashboardResponse.builder()
                .user(mapper.toUserProfileResponse(user))
                .totalBalance(totalBalance)
                .totalIncome(totalIncome)
                .totalExpense(totalExpense)
                .recentTransactions(recentTransactions)
                .recentIncomes(recentIncomes)
                .recentExpenses(recentExpenses)
                .incomeTrend(incomeTrend)
                .expenseTrend(expenseTrend)
                .monthlyOverview(monthlyOverview)
                .expenseByCategory(expenseByCategory)
                .incomeByCategory(incomeByCategory)
                .build();
    }

    private List<TrendPointResponse> buildDailyIncomeTrend(List<IncomeEntity> incomes, LocalDate fromDate) {
        Map<LocalDate, BigDecimal> byDate = new TreeMap<>();
        for (IncomeEntity income : incomes) {
            if (!income.getDate().isBefore(fromDate)) {
                byDate.merge(income.getDate(), income.getAmount(), BigDecimal::add);
            }
        }
        return byDate.entrySet().stream()
                .map(entry -> TrendPointResponse.builder()
                        .label(entry.getKey().format(DAY_LABEL_FMT))
                        .date(entry.getKey().toString())
                        .income(entry.getValue())
                        .expense(BigDecimal.ZERO)
                        .build())
                .toList();
    }

    private List<TrendPointResponse> buildDailyExpenseTrend(List<ExpenseEntity> expenses, LocalDate fromDate) {
        Map<LocalDate, BigDecimal> byDate = new TreeMap<>();
        for (ExpenseEntity expense : expenses) {
            if (!expense.getDate().isBefore(fromDate)) {
                byDate.merge(expense.getDate(), expense.getAmount(), BigDecimal::add);
            }
        }
        return byDate.entrySet().stream()
                .map(entry -> TrendPointResponse.builder()
                        .label(entry.getKey().format(DAY_LABEL_FMT))
                        .date(entry.getKey().toString())
                        .income(BigDecimal.ZERO)
                        .expense(entry.getValue())
                        .build())
                .toList();
    }

    private List<TrendPointResponse> buildMonthlyOverview(
            List<IncomeEntity> incomes,
            List<ExpenseEntity> expenses,
            LocalDate today
    ) {
        Map<YearMonth, BigDecimal> incomeByMonth = new LinkedHashMap<>();
        Map<YearMonth, BigDecimal> expenseByMonth = new LinkedHashMap<>();

        YearMonth current = YearMonth.from(today);
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = current.minusMonths(i);
            incomeByMonth.put(ym, BigDecimal.ZERO);
            expenseByMonth.put(ym, BigDecimal.ZERO);
        }

        for (IncomeEntity income : incomes) {
            YearMonth ym = YearMonth.from(income.getDate());
            if (incomeByMonth.containsKey(ym)) {
                incomeByMonth.merge(ym, income.getAmount(), BigDecimal::add);
            }
        }
        for (ExpenseEntity expense : expenses) {
            YearMonth ym = YearMonth.from(expense.getDate());
            if (expenseByMonth.containsKey(ym)) {
                expenseByMonth.merge(ym, expense.getAmount(), BigDecimal::add);
            }
        }

        List<TrendPointResponse> result = new ArrayList<>();
        for (YearMonth ym : incomeByMonth.keySet()) {
            result.add(TrendPointResponse.builder()
                    .label(ym.format(MONTH_LABEL_FMT))
                    .date(ym.toString())
                    .income(incomeByMonth.get(ym))
                    .expense(expenseByMonth.get(ym))
                    .build());
        }
        return result;
    }

    private List<CategorySummaryResponse> buildCategorySummaries(List<Object[]> rows, BigDecimal grandTotal) {
        List<CategorySummaryResponse> summaries = new ArrayList<>();
        for (Object[] row : rows) {
            Long catId = ((Number) row[0]).longValue();
            String catName = (String) row[1];
            String catIcon = (String) row[2];
            BigDecimal amount = nonNull((BigDecimal) row[3]);
            long count = ((Number) row[4]).longValue();

            double pct = grandTotal.compareTo(BigDecimal.ZERO) > 0
                    ? amount.multiply(BigDecimal.valueOf(100))
                    .divide(grandTotal, 1, RoundingMode.HALF_UP)
                    .doubleValue()
                    : 0.0;

            summaries.add(CategorySummaryResponse.builder()
                    .categoryId(catId)
                    .categoryName(catName)
                    .categoryIcon(catIcon)
                    .totalAmount(amount)
                    .count(count)
                    .percentage(pct)
                    .build());
        }
        return summaries;
    }

    private BigDecimal nonNull(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
}
