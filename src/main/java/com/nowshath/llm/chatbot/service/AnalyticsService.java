
package com.nowshath.llm.chatbot.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.dto.AnalyticsOverviewResponse;
import com.nowshath.llm.chatbot.dto.CategoryBreakdownItem;
import com.nowshath.llm.chatbot.dto.CurrencyTotal;
import com.nowshath.llm.chatbot.dto.MonthComparison;
import com.nowshath.llm.chatbot.dto.MonthSummary;
import com.nowshath.llm.chatbot.dto.MonthlyPoint;
import com.nowshath.llm.chatbot.dto.TransactionResponse;
import com.nowshath.llm.chatbot.entity.FinancialProfile;
import com.nowshath.llm.chatbot.entity.TransactionType;
import com.nowshath.llm.chatbot.repository.CategoryAggregate;
import com.nowshath.llm.chatbot.repository.FinancialProfileRepository;
import com.nowshath.llm.chatbot.repository.MonthlyAggregate;
import com.nowshath.llm.chatbot.repository.TransactionFilter;
import com.nowshath.llm.chatbot.repository.TransactionRepository;

/**
 * Dashboard analytics for the authenticated user.
 *
 * Every figure is aggregated from that user's own persisted transactions; the
 * owning user is always the JWT subject passed in by the controller and is part
 * of every WHERE clause, so no user can ever see another user's numbers.
 *
 * Two rules are non-negotiable:
 *   * savings / net cash flow is income minus expenses for a period — a flow,
 *     never a bank balance;
 *   * totals are always scoped to a single currency, because adding amounts in
 *     different currencies would require real exchange rates we do not have.
 * All arithmetic uses BigDecimal.
 */
@Service
public class AnalyticsService {

    private static final String DEFAULT_CURRENCY = "INR";
    private static final int DEFAULT_SERIES_MONTHS = 6;
    private static final int DEFAULT_RECENT_LIMIT = 5;
    private static final int MAX_RECENT_LIMIT = 20;

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final int MONEY_SCALE = 2;

    private static final String RECENT_ORDER_BY =
            "transaction_date DESC, created_at DESC, transaction_id DESC";

    private static final DateTimeFormatter SHORT_MONTH_LABEL =
            DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter FULL_MONTH_LABEL =
            DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    private final TransactionRepository transactionRepository;
    private final FinancialProfileRepository financialProfileRepository;

    public AnalyticsService(
            TransactionRepository transactionRepository,
            FinancialProfileRepository financialProfileRepository) {

        this.transactionRepository = transactionRepository;
        this.financialProfileRepository = financialProfileRepository;
    }

    // Assemble the dashboard payload for the authenticated user.
    public AnalyticsOverviewResponse overview(
            String userId,
            String currency,
            LocalDate startDate,
            LocalDate endDate,
            Integer recentLimit) {

        LocalDate today = LocalDate.now();

        FinancialProfile profile = financialProfileRepository
                .findByUserId(userId)
                .orElse(null);

        String resolvedCurrency = resolveCurrency(profile, currency);
        int limit = resolveRecentLimit(recentLimit);

        LocalDate start = resolveStart(startDate, endDate, today);
        LocalDate end = resolveEnd(endDate, today);

        if (start.isAfter(end)) {
            throw badRequest("startDate must be on or before endDate");
        }

        YearMonth currentMonth = YearMonth.from(today);
        YearMonth previousMonth = currentMonth.minusMonths(1);

        MonthSummary current = monthSummary(userId, resolvedCurrency, currentMonth);
        MonthSummary previous = monthSummary(userId, resolvedCurrency, previousMonth);

        AnalyticsOverviewResponse response = new AnalyticsOverviewResponse();

        response.setAccountType(
                profile == null || profile.getAccountType() == null
                        ? null
                        : profile.getAccountType().name()
        );
        response.setCurrency(resolvedCurrency);
        response.setStartDate(start.toString());
        response.setEndDate(end.toString());
        response.setTotals(
                rangeTotals(userId, resolvedCurrency, start, end)
        );
        long periodDays = java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1;
        LocalDate previousEnd = start.minusDays(1);
        response.setPreviousPeriodTotals(rangeTotals(userId, resolvedCurrency,
                previousEnd.minusDays(periodDays - 1), previousEnd));
        response.setCurrentMonth(current);
        response.setPreviousMonth(previous);
        response.setComparison(compare(current, previous));
        response.setMonthlySeries(
                buildSeries(userId, resolvedCurrency, start, end)
        );
        response.setExpenseByCategory(
                breakdown(userId, resolvedCurrency, TransactionType.EXPENSE, start, end)
        );
        response.setIncomeByCategory(
                breakdown(userId, resolvedCurrency, TransactionType.INCOME, start, end)
        );
        response.setRecentTransactions(
                recentTransactions(userId, resolvedCurrency, limit)
        );
        response.setAvailableCurrencies(
                transactionRepository.summarize(userId, new TransactionFilter())
        );

        return response;
    }

    // Totals for the selected period; zeroed when the user has no rows yet.
    private CurrencyTotal rangeTotals(
            String userId,
            String currency,
            LocalDate start,
            LocalDate end) {

        return summarize(userId, currency, start, end)
                .orElseGet(() -> new CurrencyTotal(
                        currency,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        0L
                ));
    }

    // One calendar month, fully aggregated (used for the month-over-month card).
    private MonthSummary monthSummary(
            String userId,
            String currency,
            YearMonth month) {

        CurrencyTotal total = summarize(
                userId,
                currency,
                month.atDay(1),
                month.atEndOfMonth()
        ).orElse(null);

        BigDecimal income = total == null
                ? BigDecimal.ZERO
                : total.getTotalIncome();
        BigDecimal expense = total == null
                ? BigDecimal.ZERO
                : total.getTotalExpense();

        return new MonthSummary(
                month.toString(),
                month.atDay(1).format(FULL_MONTH_LABEL),
                income,
                expense,
                income.subtract(expense),
                income.subtract(expense),
                total == null ? 0L : total.getTransactionCount()
        );
    }

    // Month-by-month series for the bar and line charts, with the empty months
    // in the requested range filled in as zeroes.
    private List<MonthlyPoint> buildSeries(
            String userId,
            String currency,
            LocalDate start,
            LocalDate end) {

        Map<String, MonthlyAggregate> byMonth = new LinkedHashMap<>();

        for (MonthlyAggregate aggregate : transactionRepository
                .findMonthlyTotals(userId, currency, start, end)) {

            byMonth.put(aggregate.getMonth(), aggregate);
        }

        List<MonthlyPoint> points = new ArrayList<>();

        YearMonth cursor = YearMonth.from(start);
        YearMonth last = YearMonth.from(end);

        while (!cursor.isAfter(last)) {
            MonthlyAggregate aggregate = byMonth.get(cursor.toString());

            BigDecimal income = aggregate == null
                    ? BigDecimal.ZERO
                    : aggregate.getIncome();
            BigDecimal expense = aggregate == null
                    ? BigDecimal.ZERO
                    : aggregate.getExpense();

            points.add(new MonthlyPoint(
                    cursor.toString(),
                    cursor.atDay(1).format(SHORT_MONTH_LABEL),
                    income,
                    expense,
                    income.subtract(expense)
            ));

            cursor = cursor.plusMonths(1);
        }

        return points;
    }

    // Category slices for one transaction type, each with its share of that
    // type's total so the pie chart can be rendered directly.
    private List<CategoryBreakdownItem> breakdown(
            String userId,
            String currency,
            TransactionType type,
            LocalDate start,
            LocalDate end) {

        List<CategoryAggregate> aggregates = transactionRepository
                .findCategoryTotals(userId, currency, type, start, end);

        BigDecimal total = BigDecimal.ZERO;

        for (CategoryAggregate aggregate : aggregates) {
            total = total.add(aggregate.getAmount());
        }

        List<CategoryBreakdownItem> items = new ArrayList<>();

        for (CategoryAggregate aggregate : aggregates) {
            items.add(new CategoryBreakdownItem(
                    aggregate.getCategory(),
                    aggregate.getAmount().setScale(MONEY_SCALE, RoundingMode.HALF_UP),
                    aggregate.getTransactionCount(),
                    share(aggregate.getAmount(), total)
            ));
        }

        return items;
    }

    private List<TransactionResponse> recentTransactions(
            String userId,
            String currency,
            int limit) {

        return transactionRepository
                .find(userId, filter(currency, null, null), RECENT_ORDER_BY, limit, 0)
                .stream()
                .map(TransactionResponse::from)
                .toList();
    }

    // Difference and percentage difference between the two calendar months.
    private MonthComparison compare(MonthSummary current, MonthSummary previous) {

        MonthComparison comparison = new MonthComparison();

        comparison.setIncomeChange(
                current.getIncome().subtract(previous.getIncome())
        );
        comparison.setIncomeChangePercent(
                percentChange(previous.getIncome(), current.getIncome())
        );
        comparison.setExpenseChange(
                current.getExpense().subtract(previous.getExpense())
        );
        comparison.setExpenseChangePercent(
                percentChange(previous.getExpense(), current.getExpense())
        );
        comparison.setSavingsChange(
                current.getSavings().subtract(previous.getSavings())
        );
        comparison.setSavingsChangePercent(
                percentChange(previous.getSavings(), current.getSavings())
        );
        comparison.setTransactionCountChange(
                current.getTransactionCount() - previous.getTransactionCount()
        );

        return comparison;
    }

    // Percent change with two decimals, or null when there is no baseline.
    private BigDecimal percentChange(BigDecimal previous, BigDecimal current) {

        if (previous == null || current == null || previous.signum() == 0) {
            return null;
        }

        return current.subtract(previous)
                .multiply(HUNDRED)
                .divide(previous.abs(), MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal share(BigDecimal amount, BigDecimal total) {

        if (total == null || total.signum() == 0) {
            return BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        }

        return amount.multiply(HUNDRED)
                .divide(total, MONEY_SCALE, RoundingMode.HALF_UP);
    }

    // At most one row comes back because the currency is part of the filter.
    private Optional<CurrencyTotal> summarize(
            String userId,
            String currency,
            LocalDate start,
            LocalDate end) {

        return transactionRepository
                .summarize(userId, filter(currency, start, end))
                .stream()
                .findFirst();
    }

    private TransactionFilter filter(
            String currency,
            LocalDate start,
            LocalDate end) {

        TransactionFilter filter = new TransactionFilter();
        filter.setCurrency(currency);
        filter.setStartDate(start);
        filter.setEndDate(end);
        return filter;
    }

    // Default range: the last six calendar months up to today.
    private LocalDate resolveStart(
            LocalDate startDate,
            LocalDate endDate,
            LocalDate today) {

        if (startDate != null) {
            return startDate;
        }

        LocalDate anchor = endDate != null ? endDate : today;

        return YearMonth.from(anchor)
                .minusMonths(DEFAULT_SERIES_MONTHS - 1L)
                .atDay(1);
    }

    private LocalDate resolveEnd(LocalDate endDate, LocalDate today) {

        return endDate != null ? endDate : today;
    }

    // Explicit currency wins; otherwise the profile currency, else INR.
    private String resolveCurrency(FinancialProfile profile, String requested) {

        if (requested != null && !requested.isBlank()) {
            String normalized = requested.trim().toUpperCase(Locale.ROOT);

            if (!FinancialProfileService.SUPPORTED_CURRENCIES.contains(normalized)) {
                throw badRequest(
                        "Unsupported currency. Supported codes: "
                                + String.join(", ", FinancialProfileService.SUPPORTED_CURRENCIES)
                );
            }

            return normalized;
        }

        return Optional.ofNullable(profile)
                .map(FinancialProfile::getDefaultCurrency)
                .filter(Objects::nonNull)
                .map(currency -> currency.trim().toUpperCase(Locale.ROOT))
                .filter(FinancialProfileService.SUPPORTED_CURRENCIES::contains)
                .orElse(DEFAULT_CURRENCY);
    }

    private int resolveRecentLimit(Integer requested) {

        if (requested == null) {
            return DEFAULT_RECENT_LIMIT;
        }

        if (requested < 1 || requested > MAX_RECENT_LIMIT) {
            throw badRequest(
                    "recentLimit must be between 1 and " + MAX_RECENT_LIMIT
            );
        }

        return requested;
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
