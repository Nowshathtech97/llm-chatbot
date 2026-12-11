
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;

/**
 * One slice of the category breakdown chart: what was spent (or earned) in a
 * single category over the selected period, and its {@code share} of the type
 * total expressed as a percentage with two decimals.
 */
public class CategoryBreakdownItem {

    private String category;
    private BigDecimal amount;
    private long transactionCount;
    private BigDecimal share;

    public CategoryBreakdownItem() {
    }

    public CategoryBreakdownItem(
            String category,
            BigDecimal amount,
            long transactionCount,
            BigDecimal share) {

        this.category = category;
        this.amount = amount;
        this.transactionCount = transactionCount;
        this.share = share;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public long getTransactionCount() {
        return transactionCount;
    }

    public void setTransactionCount(long transactionCount) {
        this.transactionCount = transactionCount;
    }

    // Percentage of the same transaction type's total, e.g. 34.25.
    public BigDecimal getShare() {
        return share;
    }

    public void setShare(BigDecimal share) {
        this.share = share;
    }
}
