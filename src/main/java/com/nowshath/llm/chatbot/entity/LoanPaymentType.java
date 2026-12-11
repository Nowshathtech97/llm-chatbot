
package com.nowshath.llm.chatbot.entity;

/**
 * The kind of payment made against a loan.
 *
 * <p>EMI: a regular installment payment — its principal component reduces the
 * liability and its interest component is an expense.
 * PREPAYMENT: an extra payment applied entirely to principal.
 * FORECLOSURE: a lump sum that settles the remaining principal and closes the
 * loan.
 */
public enum LoanPaymentType {
    EMI,
    PREPAYMENT,
    FORECLOSURE
}
