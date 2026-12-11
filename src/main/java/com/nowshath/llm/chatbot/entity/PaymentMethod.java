
package com.nowshath.llm.chatbot.entity;

/**
 * How a transaction was paid. CREDIT_CARD represents an actual card purchase
 * (a real expense); paying off the card bill is settlement and is handled by
 * the later credit-card module, not recorded here as another expense.
 */
public enum PaymentMethod {

    UPI,

    CASH,

    DEBIT_CARD,

    CREDIT_CARD,

    BANK_TRANSFER,

    OTHER
}
