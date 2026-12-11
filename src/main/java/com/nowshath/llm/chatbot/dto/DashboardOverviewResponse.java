
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;

/**
 * Consolidated dashboard for the authenticated user: a single read that rolls up
 * the current-month cash flow, credit cards, loans, investments, business
 * receivables / payables and reminders.
 *
 * <p>Every monetary figure belongs to one primary currency ({@code currency});
 * the underlying overview services already scope their totals to that currency
 * and no amount is ever converted or summed across currencies, because that
 * would require real exchange-rate data we do not have.
 *
 * <p>The business fields are only populated when the account type is BUSINESS;
 * for a PERSONAL account they stay at zero.
 */
public class DashboardOverviewResponse {

    private String accountType;
    private String currency;

    // Current-month cash flow (income, expense and net / savings).
    private BigDecimal incomeThisMonth;
    private BigDecimal expenseThisMonth;
    private BigDecimal netThisMonth;

    // Credit cards.
    private int creditCardCount;
    private BigDecimal cardOutstanding;
    private BigDecimal cardLimit;
    private BigDecimal cardUtilizationPercent;
    private int cardOverdueBills;

    // Loans.
    private int loanCount;
    private BigDecimal loanOutstanding;
    private BigDecimal monthlyEmi;
    private int loanOverdueInstallments;

    // Investments.
    private int investmentCount;
    private BigDecimal totalInvested;
    private BigDecimal totalCurrentValue;
    private BigDecimal totalUnrealizedPnl;
    private BigDecimal totalRealizedPnl;

    // Business receivables (populated only for a BUSINESS account).
    private BigDecimal receivablesOutstanding;
    private BigDecimal receivablesOverdue;
    private int invoiceOverdueCount;

    // Business payables (populated only for a BUSINESS account).
    private BigDecimal payablesOutstanding;
    private BigDecimal payablesOverdue;
    private int billOverdueCount;

    // Reminders.
    private int pendingReminders;
    private int overdueReminders;

    // ISO timestamp of when this snapshot was assembled.
    private String generatedAt;

    public DashboardOverviewResponse() {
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

    public BigDecimal getIncomeThisMonth() {
        return incomeThisMonth;
    }

    public void setIncomeThisMonth(BigDecimal incomeThisMonth) {
        this.incomeThisMonth = incomeThisMonth;
    }

    public BigDecimal getExpenseThisMonth() {
        return expenseThisMonth;
    }

    public void setExpenseThisMonth(BigDecimal expenseThisMonth) {
        this.expenseThisMonth = expenseThisMonth;
    }

    public BigDecimal getNetThisMonth() {
        return netThisMonth;
    }

    public void setNetThisMonth(BigDecimal netThisMonth) {
        this.netThisMonth = netThisMonth;
    }

    public int getCreditCardCount() {
        return creditCardCount;
    }

    public void setCreditCardCount(int creditCardCount) {
        this.creditCardCount = creditCardCount;
    }

    public BigDecimal getCardOutstanding() {
        return cardOutstanding;
    }

    public void setCardOutstanding(BigDecimal cardOutstanding) {
        this.cardOutstanding = cardOutstanding;
    }

    public BigDecimal getCardLimit() {
        return cardLimit;
    }

    public void setCardLimit(BigDecimal cardLimit) {
        this.cardLimit = cardLimit;
    }

    public BigDecimal getCardUtilizationPercent() {
        return cardUtilizationPercent;
    }

    public void setCardUtilizationPercent(BigDecimal cardUtilizationPercent) {
        this.cardUtilizationPercent = cardUtilizationPercent;
    }

    public int getCardOverdueBills() {
        return cardOverdueBills;
    }

    public void setCardOverdueBills(int cardOverdueBills) {
        this.cardOverdueBills = cardOverdueBills;
    }

    public int getLoanCount() {
        return loanCount;
    }

    public void setLoanCount(int loanCount) {
        this.loanCount = loanCount;
    }

    public BigDecimal getLoanOutstanding() {
        return loanOutstanding;
    }

    public void setLoanOutstanding(BigDecimal loanOutstanding) {
        this.loanOutstanding = loanOutstanding;
    }

    public BigDecimal getMonthlyEmi() {
        return monthlyEmi;
    }

    public void setMonthlyEmi(BigDecimal monthlyEmi) {
        this.monthlyEmi = monthlyEmi;
    }

    public int getLoanOverdueInstallments() {
        return loanOverdueInstallments;
    }

    public void setLoanOverdueInstallments(int loanOverdueInstallments) {
        this.loanOverdueInstallments = loanOverdueInstallments;
    }

    public int getInvestmentCount() {
        return investmentCount;
    }

    public void setInvestmentCount(int investmentCount) {
        this.investmentCount = investmentCount;
    }

    public BigDecimal getTotalInvested() {
        return totalInvested;
    }

    public void setTotalInvested(BigDecimal totalInvested) {
        this.totalInvested = totalInvested;
    }

    public BigDecimal getTotalCurrentValue() {
        return totalCurrentValue;
    }

    public void setTotalCurrentValue(BigDecimal totalCurrentValue) {
        this.totalCurrentValue = totalCurrentValue;
    }

    public BigDecimal getTotalUnrealizedPnl() {
        return totalUnrealizedPnl;
    }

    public void setTotalUnrealizedPnl(BigDecimal totalUnrealizedPnl) {
        this.totalUnrealizedPnl = totalUnrealizedPnl;
    }

    public BigDecimal getTotalRealizedPnl() {
        return totalRealizedPnl;
    }

    public void setTotalRealizedPnl(BigDecimal totalRealizedPnl) {
        this.totalRealizedPnl = totalRealizedPnl;
    }

    public BigDecimal getReceivablesOutstanding() {
        return receivablesOutstanding;
    }

    public void setReceivablesOutstanding(BigDecimal receivablesOutstanding) {
        this.receivablesOutstanding = receivablesOutstanding;
    }

    public BigDecimal getReceivablesOverdue() {
        return receivablesOverdue;
    }

    public void setReceivablesOverdue(BigDecimal receivablesOverdue) {
        this.receivablesOverdue = receivablesOverdue;
    }

    public int getInvoiceOverdueCount() {
        return invoiceOverdueCount;
    }

    public void setInvoiceOverdueCount(int invoiceOverdueCount) {
        this.invoiceOverdueCount = invoiceOverdueCount;
    }

    public BigDecimal getPayablesOutstanding() {
        return payablesOutstanding;
    }

    public void setPayablesOutstanding(BigDecimal payablesOutstanding) {
        this.payablesOutstanding = payablesOutstanding;
    }

    public BigDecimal getPayablesOverdue() {
        return payablesOverdue;
    }

    public void setPayablesOverdue(BigDecimal payablesOverdue) {
        this.payablesOverdue = payablesOverdue;
    }

    public int getBillOverdueCount() {
        return billOverdueCount;
    }

    public void setBillOverdueCount(int billOverdueCount) {
        this.billOverdueCount = billOverdueCount;
    }

    public int getPendingReminders() {
        return pendingReminders;
    }

    public void setPendingReminders(int pendingReminders) {
        this.pendingReminders = pendingReminders;
    }

    public int getOverdueReminders() {
        return overdueReminders;
    }

    public void setOverdueReminders(int overdueReminders) {
        this.overdueReminders = overdueReminders;
    }

    public String getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(String generatedAt) {
        this.generatedAt = generatedAt;
    }
}
