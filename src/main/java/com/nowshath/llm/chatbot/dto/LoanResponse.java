
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.nowshath.llm.chatbot.entity.InterestType;
import com.nowshath.llm.chatbot.entity.LoanStatus;
import com.nowshath.llm.chatbot.entity.LoanType;

/**
 * A loan with its stored and derived figures. Outstanding principal is a
 * liability (never income); the derived fields describe repayment progress.
 */
public class LoanResponse {

    private String loanId;
    private String loanName;
    private String lender;
    private LoanType loanType;
    private BigDecimal principalAmount;
    private BigDecimal interestRate;
    private InterestType interestType;
    private LocalDate startDate;
    private Integer tenureMonths;
    private BigDecimal emiAmount;
    private Integer emiDueDay;
    private String currency;
    private LoanStatus status;
    private BigDecimal outstandingPrincipal;
    private BigDecimal totalPrincipalPaid;
    private BigDecimal totalInterestPaid;
    private String notes;
    private String createdAt;
    private String updatedAt;

    // Derived repayment figures.
    private BigDecimal totalInterestPayable;
    private BigDecimal totalPayable;
    private BigDecimal totalPaid;
    private BigDecimal progressPercent;
    private int installmentsPaid;
    private int installmentsRemaining;
    private LocalDate nextDueDate;
    private BigDecimal nextInstallmentAmount;

    public LoanResponse() {
    }

    public String getLoanId() {
        return loanId;
    }

    public void setLoanId(String loanId) {
        this.loanId = loanId;
    }

    public String getLoanName() {
        return loanName;
    }

    public void setLoanName(String loanName) {
        this.loanName = loanName;
    }

    public String getLender() {
        return lender;
    }

    public void setLender(String lender) {
        this.lender = lender;
    }

    public LoanType getLoanType() {
        return loanType;
    }

    public void setLoanType(LoanType loanType) {
        this.loanType = loanType;
    }

    public BigDecimal getPrincipalAmount() {
        return principalAmount;
    }

    public void setPrincipalAmount(BigDecimal principalAmount) {
        this.principalAmount = principalAmount;
    }

    public BigDecimal getInterestRate() {
        return interestRate;
    }

    public void setInterestRate(BigDecimal interestRate) {
        this.interestRate = interestRate;
    }

    public InterestType getInterestType() {
        return interestType;
    }

    public void setInterestType(InterestType interestType) {
        this.interestType = interestType;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public Integer getTenureMonths() {
        return tenureMonths;
    }

    public void setTenureMonths(Integer tenureMonths) {
        this.tenureMonths = tenureMonths;
    }

    public BigDecimal getEmiAmount() {
        return emiAmount;
    }

    public void setEmiAmount(BigDecimal emiAmount) {
        this.emiAmount = emiAmount;
    }

    public Integer getEmiDueDay() {
        return emiDueDay;
    }

    public void setEmiDueDay(Integer emiDueDay) {
        this.emiDueDay = emiDueDay;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public LoanStatus getStatus() {
        return status;
    }

    public void setStatus(LoanStatus status) {
        this.status = status;
    }

    public BigDecimal getOutstandingPrincipal() {
        return outstandingPrincipal;
    }

    public void setOutstandingPrincipal(BigDecimal outstandingPrincipal) {
        this.outstandingPrincipal = outstandingPrincipal;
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

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }

    public BigDecimal getTotalInterestPayable() {
        return totalInterestPayable;
    }

    public void setTotalInterestPayable(BigDecimal totalInterestPayable) {
        this.totalInterestPayable = totalInterestPayable;
    }

    public BigDecimal getTotalPayable() {
        return totalPayable;
    }

    public void setTotalPayable(BigDecimal totalPayable) {
        this.totalPayable = totalPayable;
    }

    public BigDecimal getTotalPaid() {
        return totalPaid;
    }

    public void setTotalPaid(BigDecimal totalPaid) {
        this.totalPaid = totalPaid;
    }

    public BigDecimal getProgressPercent() {
        return progressPercent;
    }

    public void setProgressPercent(BigDecimal progressPercent) {
        this.progressPercent = progressPercent;
    }

    public int getInstallmentsPaid() {
        return installmentsPaid;
    }

    public void setInstallmentsPaid(int installmentsPaid) {
        this.installmentsPaid = installmentsPaid;
    }

    public int getInstallmentsRemaining() {
        return installmentsRemaining;
    }

    public void setInstallmentsRemaining(int installmentsRemaining) {
        this.installmentsRemaining = installmentsRemaining;
    }

    public LocalDate getNextDueDate() {
        return nextDueDate;
    }

    public void setNextDueDate(LocalDate nextDueDate) {
        this.nextDueDate = nextDueDate;
    }

    public BigDecimal getNextInstallmentAmount() {
        return nextInstallmentAmount;
    }

    public void setNextInstallmentAmount(BigDecimal nextInstallmentAmount) {
        this.nextInstallmentAmount = nextInstallmentAmount;
    }
}
