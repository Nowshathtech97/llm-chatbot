
package com.nowshath.llm.chatbot.repository;

import java.math.BigDecimal;

/**
 * Raw income / expense totals for one calendar month of one currency, as
 * returned by the grouped analytics query.
 */
public class MonthlyAggregate {

    private final String month;
    private final BigDecimal income;
    private final BigDecimal expense;

    public MonthlyAggregate(String month, BigDecimal income, BigDecimal expense) {
        this.month = month;
        this.income = income;
        this.expense = expense;
    }

    // Calendar month in yyyy-MM form.
    public String getMonth() {
        return month;
    }

    public BigDecimal getIncome() {
        return income;
    }

    public BigDecimal getExpense() {
        return expense;
    }
}
