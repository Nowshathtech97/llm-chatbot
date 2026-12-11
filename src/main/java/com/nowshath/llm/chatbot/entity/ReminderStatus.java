package com.nowshath.llm.chatbot.entity;

/**
 * Lifecycle of an in-app reminder. Matches the CHECK constraint on
 * financial_reminders.status.
 */
public enum ReminderStatus {

    PENDING,

    COMPLETED,

    DISMISSED
}
