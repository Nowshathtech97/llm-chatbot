
package com.nowshath.llm.chatbot.entity;

/** Settlement state of a single loan installment. */
public enum InstallmentStatus {
    PENDING,
    PAID,
    PARTIALLY_PAID,
    OVERDUE,
    MISSED
}
