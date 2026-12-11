
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.nowshath.llm.chatbot.entity.InstallmentStatus;
import com.nowshath.llm.chatbot.entity.LoanInstallment;

/**
 * One row of a loan's amortization schedule as returned to the client.
 * {@code overdue} is derived from the due date so a stale status can never be
 * shown for a past-due installment.
 */
public class LoanInstallmentResponse {

    private String installmentId;
    private String loanId;
    private String loanName;
    private Integer installmentNumber;
    private LocalDate dueDate;
    private BigDecimal openingPrincipal;
    private BigDecimal principalComponent;
    private BigDecimal interestComponent;
    private BigDecimal totalAmount;
    private BigDecimal closingPrincipal;
    private BigDecimal amountPaid;
    private BigDecimal remainingAmount;
    private InstallmentStatus status;
    private LocalDate paidDate;
    private boolean overdue;

    public LoanInstallmentResponse() {
    }

    public static LoanInstallmentResponse from(LoanInstallment installment) {

        LoanInstallmentResponse response = new LoanInstallmentResponse();

        response.setInstallmentId(installment.getInstallmentId());
        response.setLoanId(installment.getLoanId());
        response.setInstallmentNumber(installment.getInstallmentNumber());
        response.setDueDate(installment.getDueDate());
        response.setOpeningPrincipal(installment.getOpeningPrincipal());
        response.setPrincipalComponent(installment.getPrincipalComponent());
        response.setInterestComponent(installment.getInterestComponent());
        response.setTotalAmount(installment.getTotalAmount());
        response.setClosingPrincipal(installment.getClosingPrincipal());
        response.setAmountPaid(installment.getAmountPaid());
        response.setPaidDate(installment.getPaidDate());

        BigDecimal paid = installment.getAmountPaid() == null
                ? BigDecimal.ZERO
                : installment.getAmountPaid();

        BigDecimal remaining = installment.getTotalAmount()
                .subtract(paid)
                .max(BigDecimal.ZERO);

        response.setRemainingAmount(remaining);

        boolean settled = remaining.signum() == 0;

        boolean pastDue = !settled
                && installment.getDueDate() != null
                && installment.getDueDate().isBefore(LocalDate.now());

        response.setOverdue(pastDue);

        response.setStatus(pastDue
                ? InstallmentStatus.OVERDUE
                : installment.getStatus());

        return response;
    }

    public String getInstallmentId() {
        return installmentId;
    }

    public void setInstallmentId(String installmentId) {
        this.installmentId = installmentId;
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

    public Integer getInstallmentNumber() {
        return installmentNumber;
    }

    public void setInstallmentNumber(Integer installmentNumber) {
        this.installmentNumber = installmentNumber;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public BigDecimal getOpeningPrincipal() {
        return openingPrincipal;
    }

    public void setOpeningPrincipal(BigDecimal openingPrincipal) {
        this.openingPrincipal = openingPrincipal;
    }

    public BigDecimal getPrincipalComponent() {
        return principalComponent;
    }

    public void setPrincipalComponent(BigDecimal principalComponent) {
        this.principalComponent = principalComponent;
    }

    public BigDecimal getInterestComponent() {
        return interestComponent;
    }

    public void setInterestComponent(BigDecimal interestComponent) {
        this.interestComponent = interestComponent;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public BigDecimal getClosingPrincipal() {
        return closingPrincipal;
    }

    public void setClosingPrincipal(BigDecimal closingPrincipal) {
        this.closingPrincipal = closingPrincipal;
    }

    public BigDecimal getAmountPaid() {
        return amountPaid;
    }

    public void setAmountPaid(BigDecimal amountPaid) {
        this.amountPaid = amountPaid;
    }

    public BigDecimal getRemainingAmount() {
        return remainingAmount;
    }

    public void setRemainingAmount(BigDecimal remainingAmount) {
        this.remainingAmount = remainingAmount;
    }

    public InstallmentStatus getStatus() {
        return status;
    }

    public void setStatus(InstallmentStatus status) {
        this.status = status;
    }

    public LocalDate getPaidDate() {
        return paidDate;
    }

    public void setPaidDate(LocalDate paidDate) {
        this.paidDate = paidDate;
    }

    public boolean isOverdue() {
        return overdue;
    }

    public void setOverdue(boolean overdue) {
        this.overdue = overdue;
    }
}
