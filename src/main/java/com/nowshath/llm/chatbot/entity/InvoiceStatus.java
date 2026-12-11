
package com.nowshath.llm.chatbot.entity;

/** Lifecycle state of a business invoice. */
public enum InvoiceStatus {
    DRAFT,
    ISSUED,
    PARTIALLY_PAID,
    PAID,
    OVERDUE,
    CANCELLED
}
