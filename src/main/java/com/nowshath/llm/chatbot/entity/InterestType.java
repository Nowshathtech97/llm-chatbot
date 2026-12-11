
package com.nowshath.llm.chatbot.entity;

/**
 * How interest is charged on a loan.
 *
 * <p>REDUCING: interest is charged on the outstanding principal each period, so
 * the interest component falls as the loan is repaid.
 * FLAT: interest is charged once on the original principal for the whole
 * tenure and spread evenly across the installments.
 */
public enum InterestType {
    REDUCING,
    FLAT
}
