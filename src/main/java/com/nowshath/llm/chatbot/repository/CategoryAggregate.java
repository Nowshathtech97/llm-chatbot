
package com.nowshath.llm.chatbot.repository;

import java.math.BigDecimal;

/**
 * Raw total and row count for one category, as returned by the grouped
 * analytics query.
 */
public class CategoryAggregate {

    private final String category;
    private final BigDecimal amount;
    private final long transactionCount;

    public CategoryAggregate(
            String category,
            BigDecimal amount,
            long transactionCount) {

        this.category = category;
        this.amount = amount;
        this.transactionCount = transactionCount;
    }

    public String getCategory() {
        return category;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public long getTransactionCount() {
        return transactionCount;
    }
}
