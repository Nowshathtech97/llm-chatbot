
package com.nowshath.llm.chatbot.entity;

/**
 * Payment status of a credit card statement. OVERDUE is derived (past the due
 * date with a balance still outstanding) but is stored so listings and
 * reminders stay consistent.
 */
public enum StatementStatus {

    UNPAID,

    PARTIALLY_PAID,

    FULLY_PAID,

    OVERDUE
}
