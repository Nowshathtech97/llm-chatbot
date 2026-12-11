
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;

/**
 * Current calendar month compared with the previous calendar month.
 *
 * Every {@code *ChangePercent} is {@code null} when the previous month had no
 * baseline (a zero or missing value), because a percentage change from zero is
 * undefined — the client should render "—" rather than an invented figure.
 */
public class MonthComparison {

    private BigDecimal incomeChange;
    private BigDecimal incomeChangePercent;
    private BigDecimal expenseChange;
    private BigDecimal expenseChangePercent;
    private BigDecimal savingsChange;
    private BigDecimal savingsChangePercent;
    private long transactionCountChange;

    public MonthComparison() {
    }

    public BigDecimal getIncomeChange() {
        return incomeChange;
    }

    public void setIncomeChange(BigDecimal incomeChange) {
        this.incomeChange = incomeChange;
    }

    public BigDecimal getIncomeChangePercent() {
        return incomeChangePercent;
    }

    public void setIncomeChangePercent(BigDecimal incomeChangePercent) {
        this.incomeChangePercent = incomeChangePercent;
    }

    public BigDecimal getExpenseChange() {
        return expenseChange;
    }

    public void setExpenseChange(BigDecimal expenseChange) {
        this.expenseChange = expenseChange;
    }

    public BigDecimal getExpenseChangePercent() {
        return expenseChangePercent;
    }

    public void setExpenseChangePercent(BigDecimal expenseChangePercent) {
        this.expenseChangePercent = expenseChangePercent;
    }

    public BigDecimal getSavingsChange() {
        return savingsChange;
    }

    public void setSavingsChange(BigDecimal savingsChange) {
        this.savingsChange = savingsChange;
    }

    public BigDecimal getSavingsChangePercent() {
        return savingsChangePercent;
    }

    public void setSavingsChangePercent(BigDecimal savingsChangePercent) {
        this.savingsChangePercent = savingsChangePercent;
    }

    public long getTransactionCountChange() {
        return transactionCountChange;
    }

    public void setTransactionCountChange(long transactionCountChange) {
        this.transactionCountChange = transactionCountChange;
    }
}
