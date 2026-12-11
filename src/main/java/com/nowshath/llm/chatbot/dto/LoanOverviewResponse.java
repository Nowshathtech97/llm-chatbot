
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Loan dashboard for the authenticated user. Aggregate totals only include loans
 * in the primary currency; loans in other currencies stay per-loan because they
 * cannot be summed without a real exchange rate.
 */
public class LoanOverviewResponse {

    private String currency;

    private int loanCount;
    private int activeLoanCount;
    private int closedLoanCount;

    private BigDecimal totalPrincipalBorrowed;
    private BigDecimal totalOutstanding;
    private BigDecimal totalPrincipalPaid;
    private BigDecimal totalInterestPaid;
    private BigDecimal monthlyEmi;

    private int upcomingInstallmentCount;
    private int overdueInstallmentCount;

    private List<LoanResponse> loans;
    private List<LoanInstallmentResponse> upcomingInstallments;
    private List<LoanInstallmentResponse> overdueInstallments;

    public LoanOverviewResponse() {
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public int getLoanCount() {
        return loanCount;
    }

    public void setLoanCount(int loanCount) {
        this.loanCount = loanCount;
    }

    public int getActiveLoanCount() {
        return activeLoanCount;
    }

    public void setActiveLoanCount(int activeLoanCount) {
        this.activeLoanCount = activeLoanCount;
    }

    public int getClosedLoanCount() {
        return closedLoanCount;
    }

    public void setClosedLoanCount(int closedLoanCount) {
        this.closedLoanCount = closedLoanCount;
    }

    public BigDecimal getTotalPrincipalBorrowed() {
        return totalPrincipalBorrowed;
    }

    public void setTotalPrincipalBorrowed(BigDecimal totalPrincipalBorrowed) {
        this.totalPrincipalBorrowed = totalPrincipalBorrowed;
    }

    public BigDecimal getTotalOutstanding() {
        return totalOutstanding;
    }

    public void setTotalOutstanding(BigDecimal totalOutstanding) {
        this.totalOutstanding = totalOutstanding;
    }

    public BigDecimal getTotalPrincipalPaid() {
        return totalPrincipalPaid;
    }

    public void setTotalPrincipalPaid(BigDecimal totalPrincipalPaid) {
        this.totalPrincipalPaid = totalPrincipalPaid;
    }

    public BigDecimal getTotalInterestPaid() {
        return totalInterestPaid;
    }

    public void setTotalInterestPaid(BigDecimal totalInterestPaid) {
        this.totalInterestPaid = totalInterestPaid;
    }

    public BigDecimal getMonthlyEmi() {
        return monthlyEmi;
    }

    public void setMonthlyEmi(BigDecimal monthlyEmi) {
        this.monthlyEmi = monthlyEmi;
    }

    public int getUpcomingInstallmentCount() {
        return upcomingInstallmentCount;
    }

    public void setUpcomingInstallmentCount(int upcomingInstallmentCount) {
        this.upcomingInstallmentCount = upcomingInstallmentCount;
    }

    public int getOverdueInstallmentCount() {
        return overdueInstallmentCount;
    }

    public void setOverdueInstallmentCount(int overdueInstallmentCount) {
        this.overdueInstallmentCount = overdueInstallmentCount;
    }

    public List<LoanResponse> getLoans() {
        return loans;
    }

    public void setLoans(List<LoanResponse> loans) {
        this.loans = loans;
    }

    public List<LoanInstallmentResponse> getUpcomingInstallments() {
        return upcomingInstallments;
    }

    public void setUpcomingInstallments(
            List<LoanInstallmentResponse> upcomingInstallments) {
        this.upcomingInstallments = upcomingInstallments;
    }

    public List<LoanInstallmentResponse> getOverdueInstallments() {
        return overdueInstallments;
    }

    public void setOverdueInstallments(
            List<LoanInstallmentResponse> overdueInstallments) {
        this.overdueInstallments = overdueInstallments;
    }
}
