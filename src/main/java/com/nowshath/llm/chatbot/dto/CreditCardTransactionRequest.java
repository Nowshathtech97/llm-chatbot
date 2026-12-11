
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.nowshath.llm.chatbot.entity.CreditCardTransactionType;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request body for recording credit card activity. BILL_PAYMENT is rejected by
 * the service — bill payments go through the payment endpoint so a settlement
 * is never recorded as a second expense.
 */
public class CreditCardTransactionRequest {

    @NotNull(message = "Transaction type is required")
    private CreditCardTransactionType transactionType;

    @NotBlank(message = "Description is required")
    @Size(max = 255, message = "Description cannot exceed 255 characters")
    private String description;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.0", inclusive = false,
                message = "Amount must be greater than zero")
    private BigDecimal amount;

    @Size(min = 3, max = 3,
          message = "Currency must be a 3-letter ISO 4217 code")
    private String currency;

    @Size(max = 80, message = "Category cannot exceed 80 characters")
    private String category;

    @NotNull(message = "Transaction date is required")
    private LocalDate transactionDate;

    @Size(max = 1000, message = "Notes cannot exceed 1000 characters")
    private String notes;

    public CreditCardTransactionRequest() {
    }

    public CreditCardTransactionType getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(CreditCardTransactionType transactionType) {
        this.transactionType = transactionType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public LocalDate getTransactionDate() {
        return transactionDate;
    }

    public void setTransactionDate(LocalDate transactionDate) {
        this.transactionDate = transactionDate;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
