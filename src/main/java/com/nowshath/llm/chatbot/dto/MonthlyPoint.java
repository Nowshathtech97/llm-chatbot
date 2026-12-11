
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;

/**
 * One point of the monthly income / expense / net cash flow series that drives
 * the dashboard bar and line charts. Months without transactions are included
 * with zero values so the series has no gaps.
 */
public class MonthlyPoint {

    private String month;
    private String label;
    private BigDecimal income;
    private BigDecimal expense;
    private BigDecimal netCashFlow;

    public MonthlyPoint() {
    }

    public MonthlyPoint(
            String month,
            String label,
            BigDecimal income,
            BigDecimal expense,
            BigDecimal netCashFlow) {

        this.month = month;
        this.label = label;
        this.income = income;
        this.expense = expense;
        this.netCashFlow = netCashFlow;
    }

    // Calendar month in yyyy-MM form.
    public String getMonth() {
        return month;
    }

    public void setMonth(String month) {
        this.month = month;
    }

    // Short month label, e.g. "Dec 2026".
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

    public BigDecimal getNetCashFlow() {
        return netCashFlow;
    }

    public void setNetCashFlow(BigDecimal netCashFlow) {
        this.netCashFlow = netCashFlow;
    }
}
