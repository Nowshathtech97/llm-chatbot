package com.nowshath.llm.chatbot.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Conservative quality rules for estimating a monthly savings capacity. */
public final class SavingsHistoryQuality {
    public static final int MIN_TRANSACTIONS = 12;
    public static final int MIN_DISTINCT_DATES = 8;
    public static final int MIN_DISTINCT_WEEKS = 8;
    public static final int MIN_SPAN_DAYS = 60;
    public static final int WINDOW_DAYS = 90;

    private SavingsHistoryQuality() { }

    public record Assessment(int calendarSpanDays, int transactionCount,
                             int distinctDates, int distinctWeeks, boolean reliable) { }

    public static Assessment assess(
            int transactionCount,
            int distinctDates,
            int distinctWeeks,
            LocalDate firstDate,
            LocalDate lastDate,
            LocalDate windowStart,
            LocalDate windowEnd) {
        int span = firstDate == null || lastDate == null ? 0
                : Math.toIntExact(ChronoUnit.DAYS.between(firstDate, lastDate));
        boolean coversWindowEdges = firstDate != null && lastDate != null
                && !firstDate.isAfter(windowStart.plusDays(14))
                && !lastDate.isBefore(windowEnd.minusDays(14));
        boolean reliable = transactionCount >= MIN_TRANSACTIONS
                && distinctDates >= MIN_DISTINCT_DATES
                && distinctWeeks >= MIN_DISTINCT_WEEKS
                && span >= MIN_SPAN_DAYS
                && coversWindowEdges;
        return new Assessment(span, transactionCount, distinctDates, distinctWeeks, reliable);
    }
}
