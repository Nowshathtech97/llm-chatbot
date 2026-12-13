package com.nowshath.llm.chatbot.entity;

/**
 * High-level module a reminder belongs to. Matches the CHECK constraint on
 * financial_reminders.category so a reminder can never be stored with an
 * unknown category.
 */
public enum ReminderCategory {

    CREDIT_CARD,

    LOAN,

    INVOICE,

    BILL,

    INVESTMENT,

    SAVINGS_GOAL
}
