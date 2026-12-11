
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;

/**
 * Aggregated figures for one calendar month and one currency.
 *
 * {@code savings} is income minus expenses for that month; it is a cash flow,
 * not a bank balance. {@code netCashFlow} carries the same figure because both
 * terms describe that flow — neither is ever presented as an account balance.
 */
public class MonthSummary {

    private String month;
    private String label;
    private BigDecimal income;
    private BigDecimal expense;
    private BigDecimal savings;
    private BigDecimal netCashFlow;
    private long transactionCount;

    public MonthSummary() {
    }

    public MonthSummary(
            String month,
            String label,
            BigDecimal income,
            BigDecimal expense,
            BigDecimal savings,
            BigDecimal netCashFlow,
            long transactionCount) {

        this.month = month;
        this.label = label;
        this.income = income;
        this.expense = expense;
        this.savings = savings;
        this.netCashFlow = netCashFlow;
        this.transactionCount = transactionCount;
    }

    // Calendar month in yyyy-MM form.
    public String getMonth() {
        return month;
    }

    public void setMonth(String month) {
        this.month = month;
    }

    // Human readable month, e.g. "December 2026".
    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public BigDecimal getIncome() {
        return income;
    }

    public void setIncome(BigDecimal income) {
        this.income = income;
    }

    public BigDecimal getExpense() {
        return expense;
    }

    public void setExpense(BigDecimal expense) {
        this.expense = expense;
    }

    public BigDecimal getSavings() {
        return savings;
    }

    public void setSavings(BigDecimal savings) {
        this.savings = savings;
    }

    public BigDecimal getNetCashFlow() {
        return netCashFlow;
    }

    public void setNetCashFlow(BigDecimal netCashFlow) {
        this.netCashFlow = netCashFlow;
    }

    public long getTransactionCount() {
        return transactionCount;
    }

    public void setTransactionCount(long transactionCount) {
        this.transactionCount = transactionCount;
    }
}
