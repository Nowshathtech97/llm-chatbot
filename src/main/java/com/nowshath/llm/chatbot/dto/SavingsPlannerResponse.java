package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;
import java.util.List;

public record SavingsPlannerResponse(
        String currency,
        List<SavingsGoalResponse> goals,
        BigDecimal monthlySavingsCapacity,
        int historyDays,
        int transactionCount,
        int distinctTransactionDates,
        boolean historyReliable) { }
