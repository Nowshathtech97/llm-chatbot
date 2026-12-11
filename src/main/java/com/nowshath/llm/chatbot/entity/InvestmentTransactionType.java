
package com.nowshath.llm.chatbot.entity;

/**
 * The kind of movement recorded against an investment.
 *
 * <p>BUY / SELL change the quantity held and the cost basis. DIVIDEND and
 * INTEREST are realised income. FEE is a cost. CONTRIBUTION / WITHDRAWAL move
 * principal in or out without changing the units held.
 */
public enum InvestmentTransactionType {
    BUY,
    SELL,
    DIVIDEND,
    INTEREST,
    FEE,
    CONTRIBUTION,
    WITHDRAWAL
}
