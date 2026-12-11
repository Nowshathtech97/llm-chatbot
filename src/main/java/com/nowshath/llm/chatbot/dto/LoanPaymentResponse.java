
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.nowshath.llm.chatbot.entity.LoanPayment;
import com.nowshath.llm.chatbot.entity.LoanPaymentType;
import com.nowshath.llm.chatbot.entity.PaymentMethod;

/**
 * A recorded loan payment. The principal / interest split is explicit so the
 * client can show exactly how much reduced the liability and how much was
 * interest expense.
 */
public class LoanPaymentResponse {

    private String paymentId;
    private String loanId;
    private String installmentId;
    private LoanPaymentType paymentType;
    private BigDecimal amount;
    private BigDecimal principalComponent;
    private BigDecimal interestComponent;
    private String currency;
    private LocalDate paymentDate;
    private PaymentMethod paymentMethod;
    private String reference;
    private String notes;
    private String createdAt;

    public LoanPaymentResponse() {
    }

    public static LoanPaymentResponse from(LoanPayment payment) {

        LoanPaymentResponse response = new LoanPaymentResponse();

        response.setPaymentId(payment.getPaymentId());
        response.setLoanId(payment.getLoanId());
        response.setInstallmentId(payment.getInstallmentId());
        response.setPaymentType(payment.getPaymentType());
        response.setAmount(payment.getAmount());
        response.setPrincipalComponent(payment.getPrincipalComponent());
        response.setInterestComponent(payment.getInterestComponent());
        response.setCurrency(payment.getCurrency());
        response.setPaymentDate(payment.getPaymentDate());
        response.setPaymentMethod(payment.getPaymentMethod());
        response.setReference(payment.getReference());
        response.setNotes(payment.getNotes());
        response.setCreatedAt(
                payment.getCreatedAt() != null
                        ? payment.getCreatedAt().toString()
                        : null);

        return response;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(String paymentId) {
        this.paymentId = paymentId;
    }

    public String getLoanId() {
        return loanId;
    }

    public void setLoanId(String loanId) {
        this.loanId = loanId;
    }

    public String getInstallmentId() {
        return installmentId;
    }

    public void setInstallmentId(String installmentId) {
        this.installmentId = installmentId;
    }

    public LoanPaymentType getPaymentType() {
        return paymentType;
    }

    public void setPaymentType(LoanPaymentType paymentType) {
        this.paymentType = paymentType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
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

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public LocalDate getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(LocalDate paymentDate) {
        this.paymentDate = paymentDate;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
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
}
