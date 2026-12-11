
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.nowshath.llm.chatbot.entity.LoanPaymentType;
import com.nowshath.llm.chatbot.entity.PaymentMethod;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request body for recording a loan payment. The installment is optional for an
 * EMI (the earliest unpaid installment is used) but is required for an EMI when
 * several are outstanding and a specific one is being settled.
 */
public class LoanPaymentRequest {

    @Size(max = 36, message = "Invalid installment id")
    private String installmentId;

    private LoanPaymentType paymentType;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.0", inclusive = false,
                message = "Amount must be greater than zero")
    private BigDecimal amount;

    @NotNull(message = "Payment date is required")
    private LocalDate paymentDate;

    @NotNull(message = "Payment method is required")
    private PaymentMethod paymentMethod;

    @Size(max = 120, message = "Reference cannot exceed 120 characters")
    private String reference;

    @Size(max = 1000, message = "Notes cannot exceed 1000 characters")
    private String notes;

    public LoanPaymentRequest() {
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
}
