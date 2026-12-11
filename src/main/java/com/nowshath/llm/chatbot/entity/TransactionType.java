
package com.nowshath.llm.chatbot.entity;

/**
 * Direction of a financial transaction. Every transaction is either money in
 * (INCOME) or money out (EXPENSE); the sign is never stored on the amount.
 */
public enum TransactionType {

    INCOME,

    EXPENSE
}
