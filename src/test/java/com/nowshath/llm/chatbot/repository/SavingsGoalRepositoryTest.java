package com.nowshath.llm.chatbot.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;

import org.junit.jupiter.api.Test;

class SavingsGoalRepositoryTest {

    @Test
    void countsAndSumsSeparateIdenticalLedgerRowsByTheirUniqueIds() {
        LocalDate date = LocalDate.of(2026, 10, 1);
        var first = new SavingsGoalRepository.LedgerEntry(
                "transaction-1", date, "INCOME", new BigDecimal("125.00"), false);
        var second = new SavingsGoalRepository.LedgerEntry(
                "transaction-2", date, "INCOME", new BigDecimal("125.00"), false);

        var snapshot = SavingsGoalRepository.aggregateHistory(List.of(first, second));

        assertEquals(2, snapshot.transactionCount());
        assertEquals(new BigDecimal("250.00"), snapshot.netCapacity());
        assertEquals(1, snapshot.distinctDates());
    }

    @Test
    void oneLedgerRowIsReadOnceWithoutAJoinThatCouldMultiplyIt() {
        var entry = new SavingsGoalRepository.LedgerEntry(
                "transaction-1", LocalDate.of(2026, 10, 1), "INCOME", new BigDecimal("125.00"), false);

        var snapshot = SavingsGoalRepository.aggregateHistory(List.of(entry, entry));

        assertEquals(1, snapshot.transactionCount());
        assertEquals(new BigDecimal("125.00"), snapshot.netCapacity());
        assertEquals(1, snapshot.distinctDates());
        assertFalse(SavingsGoalRepository.HISTORY_ENTRIES_SQL.toUpperCase().contains("JOIN"));
        assertTrue(SavingsGoalRepository.HISTORY_ENTRIES_SQL.contains("transaction_id"));
        assertTrue(SavingsGoalRepository.HISTORY_ENTRIES_SQL.contains("t.user_id = ? AND t.currency = ?"));
        assertTrue(SavingsGoalRepository.HISTORY_ENTRIES_SQL.contains("cc.ledger_transaction_id = t.transaction_id"));
        assertTrue(SavingsGoalRepository.HISTORY_ENTRIES_SQL.contains("cc.transaction_type = 'REFUND'"));
    }

    @Test
    void signedCreditCardRefundOffsetsExpenseInsteadOfBecomingIncome() {
        LocalDate date = LocalDate.of(2026, 10, 1);
        var income = new SavingsGoalRepository.LedgerEntry(
                "income", date, "INCOME", new BigDecimal("100.00"), false);
        var purchase = new SavingsGoalRepository.LedgerEntry(
                "purchase", date, "EXPENSE", new BigDecimal("100.00"), false);
        var refund = new SavingsGoalRepository.LedgerEntry(
                "refund", date, "EXPENSE", new BigDecimal("-30.00"), true);

        var snapshot = SavingsGoalRepository.aggregateHistory(List.of(income, purchase, refund));

        assertEquals(new BigDecimal("30.00"), snapshot.netCapacity());
        assertEquals(3, snapshot.transactionCount());
    }

    @Test
    void unrelatedNegativeExpenseDoesNotIncreaseCapacityOrHistoryCount() {
        LocalDate date = LocalDate.of(2026, 10, 1);
        var income = new SavingsGoalRepository.LedgerEntry(
                "income", date, "INCOME", new BigDecimal("100.00"), false);
        var unverifiedNegative = new SavingsGoalRepository.LedgerEntry(
                "unverified", date, "EXPENSE", new BigDecimal("-30.00"), false);

        var snapshot = SavingsGoalRepository.aggregateHistory(List.of(income, unverifiedNegative));

        assertEquals(new BigDecimal("100.00"), snapshot.netCapacity());
        assertEquals(1, snapshot.transactionCount());
    }

    @Test
    void positiveExpensesDecreaseCapacity() {
        LocalDate date = LocalDate.of(2026, 10, 1);
        var income = new SavingsGoalRepository.LedgerEntry(
                "income", date, "INCOME", new BigDecimal("100.00"), false);
        var expense = new SavingsGoalRepository.LedgerEntry(
                "expense", date, "EXPENSE", new BigDecimal("40.00"), false);

        var snapshot = SavingsGoalRepository.aggregateHistory(List.of(income, expense));

        assertEquals(new BigDecimal("60.00"), snapshot.netCapacity());
        assertEquals(2, snapshot.transactionCount());
    }

    @Test
    void aggregatesEightDistinctMondayBasedWeeksAndTwelveRows() {
        LocalDate windowStart = LocalDate.of(2026, 1, 5); // Monday
        List<SavingsGoalRepository.LedgerEntry> entries = new ArrayList<>();
        int[] weekOffsets = { 0, 1, 2, 3, 4, 5, 7, 11 };
        int id = 0;
        int weekIndex = 0;
        for (int weekOffset : weekOffsets) {
            LocalDate date = windowStart.plusWeeks(weekOffset);
            entries.add(new SavingsGoalRepository.LedgerEntry(
                    "income-" + id++, date, "INCOME", BigDecimal.ONE, false));
            if (weekIndex++ < 4) {
                entries.add(new SavingsGoalRepository.LedgerEntry(
                        "income-" + id++, date, "INCOME", BigDecimal.ONE, false));
            }
        }

        var snapshot = SavingsGoalRepository.aggregateHistory(entries);
        var quality = com.nowshath.llm.chatbot.service.SavingsHistoryQuality.assess(
                snapshot.transactionCount(), snapshot.distinctDates(), snapshot.distinctWeeks(),
                snapshot.firstDate(), snapshot.lastDate(), windowStart, windowStart.plusDays(89));

        assertEquals(12, snapshot.transactionCount());
        assertEquals(8, snapshot.distinctDates());
        assertEquals(8, snapshot.distinctWeeks());
        assertTrue(quality.reliable());
    }
}
