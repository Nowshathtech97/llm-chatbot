package com.nowshath.llm.chatbot.dto;

/** User-scoped reminder generation preferences. */
public record ReminderPreferences(
        boolean creditCards,
        boolean loans,
        boolean business,
        boolean savingsGoals,
        boolean investments,
        int leadTimeDays) {
    public static ReminderPreferences defaults() {
        return new ReminderPreferences(true, true, true, true, true, 7);
    }
}
