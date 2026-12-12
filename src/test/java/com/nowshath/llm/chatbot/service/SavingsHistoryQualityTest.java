package com.nowshath.llm.chatbot.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class SavingsHistoryQualityTest {
    private final LocalDate start = LocalDate.of(2026, 1, 5);
    private final LocalDate end = start.plusDays(89);

    private LocalDate firstCoveredDate() { return start.plusDays(14); }
    private LocalDate lastCoveredDate() { return end.minusDays(14); }

    private SavingsHistoryQuality.Assessment assess(
            int transactions, int dates, int weeks, LocalDate first, LocalDate last) {
        return SavingsHistoryQuality.assess(transactions, dates, weeks, first, last, start, end);
    }

    @Test
    void oneOldTransactionDoesNotEstablishHistory() {
        var quality = SavingsHistoryQuality.assess(1, 1, 1, start, start, start, end);
        assertFalse(quality.reliable());
    }

    @Test
    void oneRecentTransactionDoesNotEstablishHistory() {
        var quality = SavingsHistoryQuality.assess(1, 1, 1, end, end, start, end);
        assertFalse(quality.reliable());
    }

    @Test
    void transactionsClusteredOnOneDateDoNotEstablishHistory() {
        LocalDate clustered = start.plusDays(40);
        var quality = SavingsHistoryQuality.assess(5, 1, 1, clustered, clustered, start, end);
        assertFalse(quality.reliable());
    }

    @Test
    void distributedTransactionsAcrossWindowEstablishHistory() {
        var quality = SavingsHistoryQuality.assess(
                13, 13, 13, start, start.plusDays(84), start, end);
        assertTrue(quality.reliable());
    }

    @Test
    void noTransactionHistoryDoesNotEstablishHistory() {
        var quality = SavingsHistoryQuality.assess(0, 0, 0, null, null, start, end);
        assertFalse(quality.reliable());
        assertTrue(quality.calendarSpanDays() == 0);
    }

    @Test
    void exactlyTwelveUniqueTransactionsMeetTransactionMinimum() {
        assertTrue(assess(12, 8, 8, firstCoveredDate(), lastCoveredDate()).reliable());
        assertFalse(assess(11, 8, 8, firstCoveredDate(), lastCoveredDate()).reliable());
    }

    @Test
    void exactlyEightDistinctDatesMeetDateMinimum() {
        assertTrue(assess(12, 8, 8, firstCoveredDate(), lastCoveredDate()).reliable());
        assertFalse(assess(12, 7, 8, firstCoveredDate(), lastCoveredDate()).reliable());
    }

    @Test
    void exactlyEightMondayBasedWeeksMeetWeekMinimum() {
        assertTrue(assess(12, 8, 8, firstCoveredDate(), lastCoveredDate()).reliable());
        assertFalse(assess(12, 8, 7, firstCoveredDate(), lastCoveredDate()).reliable());
    }

    @Test
    void sixtyElapsedDaysCannotMeetBothEdgesInANinetyDayWindow() {
        // A 90-date inclusive window spans 89 elapsed days. Its two 14-day
        // coverage margins require at least 61 elapsed days between activity.
        assertFalse(assess(12, 8, 8, firstCoveredDate(), end.minusDays(15)).reliable());
        assertFalse(assess(12, 8, 8, firstCoveredDate(), end.minusDays(16)).reliable());
        assertTrue(assess(12, 8, 8, firstCoveredDate(), lastCoveredDate()).reliable());
        assertEquals(61, SavingsHistoryQuality.assess(12, 8, 8,
                firstCoveredDate(), lastCoveredDate(), start, end).calendarSpanDays());
    }

    @Test
    void exactFourteenDayCoverageAtBothEdgesIsAccepted() {
        assertTrue(assess(12, 8, 8, start.plusDays(14), end.minusDays(14)).reliable());
    }

    @Test
    void oneDayOutsideEitherCoverageEdgeIsRejected() {
        assertFalse(assess(12, 8, 8, start.plusDays(15), end.minusDays(13)).reliable());
        assertFalse(assess(12, 8, 8, start.plusDays(13), end.minusDays(15)).reliable());
    }
}
