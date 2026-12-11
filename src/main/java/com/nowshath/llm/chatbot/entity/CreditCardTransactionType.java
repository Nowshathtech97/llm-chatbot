
package com.nowshath.llm.chatbot.entity;

/**
 * Kind of activity recorded against a credit card.
 *
 * Accounting rules (see the Phase 5 specification):
 *   * PURCHASE, FEE and INTEREST are expenses — they also create an EXPENSE
 *     row in the transactions ledger so they are counted exactly once.
 *   * REFUND reduces the card outstanding and is stored as a negative EXPENSE
 *     transaction so it nets against the original purchase in reporting.
 *   * ADJUSTMENT is a balance-only correction (e.g. a goodwill credit) and does
 *     not touch the income/expense ledger.
 *   * BILL_PAYMENT is a liability settlement, never a new expense. Payments are
 *     recorded through the card payment endpoint (credit_card_payments) rather
 *     than here, so a payment is never double counted.
 */
public enum CreditCardTransactionType {

    PURCHASE,

    REFUND,

    FEE,

    INTEREST,

    ADJUSTMENT,

    BILL_PAYMENT
}
