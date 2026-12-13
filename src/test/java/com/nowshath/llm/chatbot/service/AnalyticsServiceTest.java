
package com.nowshath.llm.chatbot.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.dto.AnalyticsOverviewResponse;
import com.nowshath.llm.chatbot.dto.CurrencyTotal;
import com.nowshath.llm.chatbot.entity.AccountType;
import com.nowshath.llm.chatbot.entity.FinancialProfile;
import com.nowshath.llm.chatbot.entity.PaymentMethod;
import com.nowshath.llm.chatbot.entity.Transaction;
import com.nowshath.llm.chatbot.entity.TransactionType;
import com.nowshath.llm.chatbot.repository.CategoryAggregate;
import com.nowshath.llm.chatbot.repository.FinancialProfileRepository;
import com.nowshath.llm.chatbot.repository.MonthlyAggregate;
import com.nowshath.llm.chatbot.repository.TransactionFilter;
import com.nowshath.llm.chatbot.repository.TransactionRepository;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    private static final String USER_ID = "user-1";
    private static final String OTHER_USER_ID = "user-2";

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private FinancialProfileRepository financialProfileRepository;

    @InjectMocks
    private AnalyticsService analyticsService;

    private FinancialProfile profile(String currency, AccountType type) {

        FinancialProfile profile = new FinancialProfile();
        profile.setUserId(USER_ID);
        profile.setAccountType(type);
        profile.setDefaultCurrency(currency);

        return profile;
    }

    private CurrencyTotal total(
            String currency,
            String income,
            String expense,
            long count) {

        BigDecimal incomeValue = new BigDecimal(income);
        BigDecimal expenseValue = new BigDecimal(expense);

        return new CurrencyTotal(
                currency,
                incomeValue,
                expenseValue,
                incomeValue.subtract(expenseValue),
                count
        );
    }

    private Transaction transaction(String type, String amount, String currency) {

        Transaction transaction = new Transaction();
        transaction.setTransactionId("tx-1");
        transaction.setUserId(USER_ID);
        transaction.setTransactionType(TransactionType.valueOf(type));
        transaction.setAmount(new BigDecimal(amount));
        transaction.setCurrency(currency);
        transaction.setCategory("Food");
        transaction.setDescription("Lunch");
        transaction.setPaymentMethod(PaymentMethod.UPI);
        transaction.setTransactionDate(LocalDate.of(2026, 2, 10));

        return transaction;
    }

    // Answers the user's per-currency period totals, keyed by the filter's start
    // date (a null key answers the "all transactions" call that feeds the
    // currency switcher).
    private void stubSummaries(Map<LocalDate, List<CurrencyTotal>> totalsByStart) {

        when(transactionRepository.summarize(eq(USER_ID), any(TransactionFilter.class)))
                .thenAnswer(invocation -> {
                    TransactionFilter filter = invocation.getArgument(1);
                    return totalsByStart.getOrDefault(filter.getStartDate(), List.of());
                });
    }

    private void stubRepositories(
            List<MonthlyAggregate> monthly,
            List<CategoryAggregate> expenses,
            List<CategoryAggregate> income,
            List<Transaction> recent) {

        when(transactionRepository.findMonthlyTotals(
                eq(USER_ID), anyString(), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(monthly);

        when(transactionRepository.findCategoryTotals(
                eq(USER_ID), anyString(), eq(TransactionType.EXPENSE),
                any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(expenses);

        when(transactionRepository.findCategoryTotals(
                eq(USER_ID), anyString(), eq(TransactionType.INCOME),
                any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(income);

        when(transactionRepository.find(
                eq(USER_ID), any(TransactionFilter.class), anyString(), anyInt(), anyInt()))
                .thenReturn(recent);
    }

    private void stubEmptyRepositories() {

        stubSummaries(new HashMap<>());
        stubRepositories(List.of(), List.of(), List.of(), List.of());
    }

    private static void assertMoney(String expected, BigDecimal actual) {

        assertNotNull(actual);
        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }

    @Test
    void usesProfileCurrencyAndAccountTypeWhenNoneRequested() {

        when(financialProfileRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(profile("INR", AccountType.BUSINESS)));

        stubEmptyRepositories();

        AnalyticsOverviewResponse response = analyticsService.overview(
                USER_ID,
                null,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 3, 31),
                null
        );

        assertEquals("INR", response.getCurrency());
        assertEquals("BUSINESS", response.getAccountType());
        assertEquals("2026-01-01", response.getStartDate());
        assertEquals("2026-03-31", response.getEndDate());
        assertEquals(3, response.getMonthlySeries().size());
    }

    @Test
    void defaultsRangeToTheLastSixCalendarMonths() {

        when(financialProfileRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(profile("INR", AccountType.PERSONAL)));

        stubEmptyRepositories();

        AnalyticsOverviewResponse response = analyticsService.overview(
                USER_ID, null, null, null, null
        );

        LocalDate today = LocalDate.now();
        YearMonth expectedStart = YearMonth.from(today).minusMonths(5);

        assertEquals(expectedStart.atDay(1).toString(), response.getStartDate());
        assertEquals(today.toString(), response.getEndDate());
        assertEquals(6, response.getMonthlySeries().size());
    }

    @Test
    void rejectsUnsupportedCurrency() {

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> analyticsService.overview(USER_ID, "JPY", null, null, null)
        );

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }

    @Test
    void rejectsStartDateAfterEndDate() {

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> analyticsService.overview(
                        USER_ID,
                        "INR",
                        LocalDate.of(2026, 3, 1),
                        LocalDate.of(2026, 1, 1),
                        null
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }

    @Test
    void rejectsRecentLimitOutsideAllowedRange() {

        assertEquals(
                HttpStatus.BAD_REQUEST,
                assertThrows(
                        ResponseStatusException.class,
                        () -> analyticsService.overview(USER_ID, "INR", null, null, 0)
                ).getStatusCode()
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                assertThrows(
                        ResponseStatusException.class,
                        () -> analyticsService.overview(USER_ID, "INR", null, null, 21)
                ).getStatusCode()
        );
    }

    @Test
    void computesPeriodTotalsAndZeroFillsMissingMonths() {

        Map<LocalDate, List<CurrencyTotal>> totals = new HashMap<>();
        totals.put(
                LocalDate.of(2026, 2, 1),
                List.of(total("INR", "1000.00", "400.00", 3))
        );

        stubSummaries(totals);
        stubRepositories(
                List.of(
                        new MonthlyAggregate(
                                "2026-02",
                                new BigDecimal("600.00"),
                                new BigDecimal("200.00")
                        ),
                        new MonthlyAggregate(
                                "2026-04",
                                new BigDecimal("400.00"),
                                new BigDecimal("200.00")
                        )
                ),
                List.of(),
                List.of(),
                List.of()
        );

        AnalyticsOverviewResponse response = analyticsService.overview(
                USER_ID,
                "INR",
                LocalDate.of(2026, 2, 1),
                LocalDate.of(2026, 4, 30),
                null
        );

        assertMoney("1000.00", response.getTotals().getTotalIncome());
        assertMoney("400.00", response.getTotals().getTotalExpense());
        assertMoney("600.00", response.getTotals().getNetCashFlow());
        assertEquals(3L, response.getTotals().getTransactionCount());

        assertEquals(3, response.getMonthlySeries().size());
        assertEquals("2026-02", response.getMonthlySeries().get(0).getMonth());
        assertEquals("2026-03", response.getMonthlySeries().get(1).getMonth());
        assertEquals("2026-04", response.getMonthlySeries().get(2).getMonth());

        // March has no transactions and must still be present, as zeroes.
        assertMoney("0", response.getMonthlySeries().get(1).getIncome());
        assertMoney("0", response.getMonthlySeries().get(1).getExpense());
        assertMoney("0", response.getMonthlySeries().get(1).getNetCashFlow());

        assertMoney("400.00", response.getMonthlySeries().get(0).getNetCashFlow());
        assertMoney("200.00", response.getMonthlySeries().get(2).getNetCashFlow());
    }

    @Test
    void comparesCurrentMonthWithPreviousMonth() {

        YearMonth current = YearMonth.from(LocalDate.now());
        YearMonth previous = current.minusMonths(1);

        Map<LocalDate, List<CurrencyTotal>> totals = new HashMap<>();
        totals.put(previous.atDay(1), List.of(total("INR", "1000.00", "500.00", 2)));
        totals.put(current.atDay(1), List.of(total("INR", "1500.00", "400.00", 3)));

        stubSummaries(totals);
        stubRepositories(List.of(), List.of(), List.of(), List.of());

        AnalyticsOverviewResponse response = analyticsService.overview(
                USER_ID, "INR", current.atDay(1), current.atEndOfMonth(), null
        );

        assertEquals(current.toString(), response.getCurrentMonth().getMonth());
        assertEquals(previous.toString(), response.getPreviousMonth().getMonth());

        assertMoney("1500.00", response.getCurrentMonth().getIncome());
        assertMoney("1100.00", response.getCurrentMonth().getSavings());

        // Savings and net cash flow are the same flow, not a bank balance.
        assertEquals(
                0,
                response.getCurrentMonth()
                        .getSavings()
                        .compareTo(response.getCurrentMonth().getNetCashFlow())
        );

        assertMoney("500.00", response.getComparison().getIncomeChange());
        assertMoney("50.00", response.getComparison().getIncomeChangePercent());
        assertMoney("-100.00", response.getComparison().getExpenseChange());
        assertMoney("-20.00", response.getComparison().getExpenseChangePercent());
        assertMoney("600.00", response.getComparison().getSavingsChange());
        assertMoney("120.00", response.getComparison().getSavingsChangePercent());
        assertEquals(1L, response.getComparison().getTransactionCountChange());
    }

    @Test
    void percentChangeIsNullWithoutAPreviousMonthBaseline() {

        YearMonth current = YearMonth.from(LocalDate.now());

        Map<LocalDate, List<CurrencyTotal>> totals = new HashMap<>();
        totals.put(current.atDay(1), List.of(total("INR", "1500.00", "400.00", 3)));

        stubSummaries(totals);
        stubRepositories(List.of(), List.of(), List.of(), List.of());

        AnalyticsOverviewResponse response = analyticsService.overview(
                USER_ID, "INR", current.atDay(1), current.atEndOfMonth(), null
        );

        assertMoney("0", response.getPreviousMonth().getIncome());
        assertMoney("1500.00", response.getComparison().getIncomeChange());
        assertNull(response.getComparison().getIncomeChangePercent());
        assertNull(response.getComparison().getExpenseChangePercent());
        assertNull(response.getComparison().getSavingsChangePercent());
    }

    @Test
    void computesCategorySharesOfTheTypeTotal() {

        stubSummaries(new HashMap<>());
        stubRepositories(
                List.of(),
                List.of(
                        new CategoryAggregate("Rent", new BigDecimal("700.00"), 1L),
                        new CategoryAggregate("Food", new BigDecimal("300.00"), 4L)
                ),
                List.of(),
                List.of()
        );

        AnalyticsOverviewResponse response = analyticsService.overview(
                USER_ID, "INR", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28), null
        );

        assertEquals(2, response.getExpenseByCategory().size());

        assertEquals("Rent", response.getExpenseByCategory().get(0).getCategory());
        assertMoney("700.00", response.getExpenseByCategory().get(0).getAmount());
        assertMoney("70.00", response.getExpenseByCategory().get(0).getShare());

        assertEquals("Food", response.getExpenseByCategory().get(1).getCategory());
        assertMoney("30.00", response.getExpenseByCategory().get(1).getShare());
        assertEquals(4L, response.getExpenseByCategory().get(1).getTransactionCount());
    }

    @Test
    void returnsZeroedTotalsForAUserWithoutTransactions() {

        stubEmptyRepositories();

        AnalyticsOverviewResponse response = analyticsService.overview(
                USER_ID,
                "USD",
                LocalDate.of(2026, 2, 1),
                LocalDate.of(2026, 2, 28),
                3
        );

        assertMoney("0", response.getTotals().getTotalIncome());
        assertMoney("0", response.getTotals().getTotalExpense());
        assertMoney("0", response.getTotals().getNetCashFlow());
        assertEquals(0L, response.getTotals().getTransactionCount());
        assertEquals("USD", response.getTotals().getCurrency());
        assertEquals(0, response.getRecentTransactions().size());
        assertEquals(0, response.getAvailableCurrencies().size());
    }

    @Test
    void returnsRecentTransactionsInTheSelectedCurrencyOnly() {

        stubSummaries(new HashMap<>());
        stubRepositories(
                List.of(),
                List.of(),
                List.of(),
                List.of(transaction("INCOME", "500.00", "AED"))
        );

        AnalyticsOverviewResponse response = analyticsService.overview(
                USER_ID, "AED", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28), 3
        );

        assertEquals(1, response.getRecentTransactions().size());
        assertEquals(
                TransactionType.INCOME,
                response.getRecentTransactions().get(0).getTransactionType()
        );
        assertMoney("500.00", response.getRecentTransactions().get(0).getAmount());

        ArgumentCaptor<TransactionFilter> captor =
                ArgumentCaptor.forClass(TransactionFilter.class);

        verify(transactionRepository).find(
                eq(USER_ID), captor.capture(), anyString(), eq(3), eq(0)
        );

        assertEquals("AED", captor.getValue().getCurrency());
        assertNull(captor.getValue().getStartDate());
    }

    @Test
    void scopesEveryAggregateToTheAuthenticatedUser() {

        stubEmptyRepositories();

        analyticsService.overview(
                USER_ID, "INR", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28), 2
        );

        verify(transactionRepository, atLeastOnce())
                .summarize(eq(USER_ID), any(TransactionFilter.class));
        verify(transactionRepository).findMonthlyTotals(
                eq(USER_ID), eq("INR"),
                eq(LocalDate.of(2026, 2, 1)), eq(LocalDate.of(2026, 2, 28))
        );
        verify(transactionRepository).findCategoryTotals(
                eq(USER_ID), eq("INR"), eq(TransactionType.EXPENSE),
                eq(LocalDate.of(2026, 2, 1)), eq(LocalDate.of(2026, 2, 28))
        );
        verify(transactionRepository).find(
                eq(USER_ID), any(TransactionFilter.class), anyString(), eq(2), eq(0)
        );

        verify(transactionRepository, never())
                .summarize(eq(OTHER_USER_ID), any(TransactionFilter.class));
        verify(transactionRepository, never())
                .findMonthlyTotals(
                        eq(OTHER_USER_ID), anyString(),
                        any(LocalDate.class), any(LocalDate.class)
                );
    }

    @Test
    void reportsEveryCurrencySeparatelyWithoutCombiningThem() {

        Map<LocalDate, List<CurrencyTotal>> totals = new HashMap<>();
        totals.put(
                null,
                List.of(
                        total("INR", "1000.00", "400.00", 3),
                        total("AED", "0.00", "250.00", 1)
                )
        );

        stubSummaries(totals);
        stubRepositories(List.of(), List.of(), List.of(), List.of());

        AnalyticsOverviewResponse response = analyticsService.overview(
                USER_ID, "INR", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28), null
        );

        assertEquals(2, response.getAvailableCurrencies().size());
        assertMoney("0", response.getTotals().getTotalIncome());
        assertMoney("1000.00", response.getAvailableCurrencies().get(0).getTotalIncome());
        assertMoney("250.00", response.getAvailableCurrencies().get(1).getTotalExpense());
        assertMoney("250.00", response.getAvailableCurrencies().get(1).getNetCashFlow().negate());
    }

    @Test
    void comparesAnInclusiveCustomRangeWithThePreviousEqualLengthRange() {
        LocalDate start = LocalDate.of(2026, 1, 5);
        LocalDate end = LocalDate.of(2026, 1, 11);
        Map<LocalDate, List<CurrencyTotal>> totals = new HashMap<>();
        totals.put(start, List.of(total("INR", "70", "20", 2)));
        totals.put(LocalDate.of(2025, 12, 29), List.of(total("INR", "50", "10", 1)));
        stubSummaries(totals);
        stubRepositories(List.of(), List.of(), List.of(), List.of());

        AnalyticsOverviewResponse response = analyticsService.overview(USER_ID, "INR", start, end, null);

        assertMoney("70", response.getTotals().getTotalIncome());
        assertMoney("50", response.getPreviousPeriodTotals().getTotalIncome());
        assertMoney("40", response.getPreviousPeriodTotals().getNetCashFlow());
    }

    @ParameterizedTest
    @CsvSource({"2026-02-02,2026-02-08", "2026-02-01,2026-02-28", "2026-01-01,2026-12-31", "2026-02-03,2026-03-17"})
    void acceptsWeeklyMonthlyYearlyAndCustomInclusiveRanges(String from, String to) {
        stubEmptyRepositories();
        LocalDate start=LocalDate.parse(from), end=LocalDate.parse(to);
        AnalyticsOverviewResponse response=analyticsService.overview(USER_ID,"INR",start,end,null);
        assertEquals(from,response.getStartDate());
        assertEquals(to,response.getEndDate());
    }
}
