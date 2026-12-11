
package com.nowshath.llm.chatbot.entity;

/** Lifecycle state of a supplier bill (a payable). */
public enum BillStatus {
    UNPAID,
    PARTIALLY_PAID,
    PAID,
    OVERDUE
}
