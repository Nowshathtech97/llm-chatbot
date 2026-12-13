
package com.nowshath.llm.chatbot.dto;

import java.util.List;

/**
 * Everything the Personal / Business dashboard needs for one request, all of it
 * aggregated from the authenticated user's own transactions in PostgreSQL.
 *
 * Every monetary figure belongs to a single currency ({@code currency}); no
 * amounts in different currencies are ever added together or converted, because
 * that would require real exchange-rate data. {@code availableCurrencies} lets
 * the client show which other currencies the user also holds, each with its own
 * separate totals.
 */
public class AnalyticsOverviewResponse {

    private String accountType;
    private String currency;
    private String startDate;
    private String endDate;

    // Totals for the selected period (income, expense, net cash flow, count).
    private CurrencyTotal totals;
    private CurrencyTotal previousPeriodTotals;

    // Calendar-month figures and the month-over-month comparison.
    private MonthSummary currentMonth;
    private MonthSummary previousMonth;
    private MonthComparison comparison;

    // Chart series.
    private List<MonthlyPoint> monthlySeries;
    private List<CategoryBreakdownItem> expenseByCategory;
    private List<CategoryBreakdownItem> incomeByCategory;

    // Most recent transactions in the selected currency.
    private List<TransactionResponse> recentTransactions;

    // Per-currency totals across all of the user's transactions.
    private List<CurrencyTotal> availableCurrencies;
    private FinancialModuleReports moduleReports;

    public AnalyticsOverviewResponse() {
    }

    public String getAccountType() {
        return accountType;
    }

    public void setAccountType(String accountType) {
        this.accountType = accountType;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getStartDate() {
        return startDate;
    }

    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }

    public CurrencyTotal getTotals() {
        return totals;
    }

    public void setTotals(CurrencyTotal totals) {
        this.totals = totals;
    }
    public CurrencyTotal getPreviousPeriodTotals() { return previousPeriodTotals; }
    public void setPreviousPeriodTotals(CurrencyTotal value) { this.previousPeriodTotals = value; }

    public MonthSummary getCurrentMonth() {
        return currentMonth;
    }

    public void setCurrentMonth(MonthSummary currentMonth) {
        this.currentMonth = currentMonth;
    }

    public MonthSummary getPreviousMonth() {
        return previousMonth;
    }

    public void setPreviousMonth(MonthSummary previousMonth) {
        this.previousMonth = previousMonth;
    }

    public MonthComparison getComparison() {
        return comparison;
    }

    public void setComparison(MonthComparison comparison) {
        this.comparison = comparison;
    }

    public List<MonthlyPoint> getMonthlySeries() {
        return monthlySeries;
    }

    public void setMonthlySeries(List<MonthlyPoint> monthlySeries) {
        this.monthlySeries = monthlySeries;
    }

    public List<CategoryBreakdownItem> getExpenseByCategory() {
        return expenseByCategory;
    }

    public void setExpenseByCategory(
            List<CategoryBreakdownItem> expenseByCategory) {

        this.expenseByCategory = expenseByCategory;
    }

    public List<CategoryBreakdownItem> getIncomeByCategory() {
        return incomeByCategory;
    }

    public void setIncomeByCategory(
            List<CategoryBreakdownItem> incomeByCategory) {

        this.incomeByCategory = incomeByCategory;
    }

    public List<TransactionResponse> getRecentTransactions() {
        return recentTransactions;
    }

    public void setRecentTransactions(
            List<TransactionResponse> recentTransactions) {

        this.recentTransactions = recentTransactions;
    }

    public List<CurrencyTotal> getAvailableCurrencies() {
        return availableCurrencies;
    }

    public void setAvailableCurrencies(
            List<CurrencyTotal> availableCurrencies) {

        this.availableCurrencies = availableCurrencies;
    }

    public FinancialModuleReports getModuleReports() { return moduleReports; }
    public void setModuleReports(FinancialModuleReports moduleReports) { this.moduleReports = moduleReports; }
}
