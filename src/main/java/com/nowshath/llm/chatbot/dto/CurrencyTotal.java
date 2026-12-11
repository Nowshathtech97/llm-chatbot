
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;

/**
 * Income / expense totals for a single currency over the filtered period:
 *   netCashFlow = totalIncome - totalExpense.
 */
public class CurrencyTotal {

    private String currency;
    private BigDecimal totalIncome;
    private BigDecimal totalExpense;
    private BigDecimal netCashFlow;
    private long transactionCount;

    public CurrencyTotal() {
    }

    public CurrencyTotal(
            String currency,
            BigDecimal totalIncome,
            BigDecimal totalExpense,
            BigDecimal netCashFlow,
            long transactionCount) {

        this.currency = currency;
        this.totalIncome = totalIncome;
        this.totalExpense = totalExpense;
        this.netCashFlow = netCashFlow;
        this.transactionCount = transactionCount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public BigDecimal getTotalIncome() {
        return totalIncome;
    }

    public void setTotalIncome(BigDecimal totalIncome) {
        this.totalIncome = totalIncome;
    }

    public BigDecimal getTotalExpense() {
        return totalExpense;
    }

    public void setTotalExpense(BigDecimal totalExpense) {
        this.totalExpense = totalExpense;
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
