package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SavingsGoalResponse(
        String goalId, String name, BigDecimal targetAmount,
        BigDecimal savedAmount, BigDecimal remainingAmount, String currency,
        LocalDate targetDate, BigDecimal monthlyTarget, LocalDate estimatedCompletionDate,
        String status, BigDecimal progressPercent, BigDecimal monthlySavingsCapacity,
        int historyDays, boolean historyReliable) { }
