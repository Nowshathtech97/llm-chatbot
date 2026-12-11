
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;

import com.nowshath.llm.chatbot.entity.PaymentMethod;
import com.nowshath.llm.chatbot.entity.Transaction;
import com.nowshath.llm.chatbot.entity.TransactionType;

/**
 * Response representation of a single transaction.
 */
public class TransactionResponse {

    private String transactionId;
    private TransactionType transactionType;
    private BigDecimal amount;
    private String currency;
    private String categoryId;
    private String category;
    private String description;
    private PaymentMethod paymentMethod;
    private String transactionDate;
    private String notes;
    private String createdAt;
    private String updatedAt;

    public TransactionResponse() {
    }

    public static TransactionResponse from(Transaction transaction) {

        TransactionResponse response = new TransactionResponse();

        response.setTransactionId(transaction.getTransactionId());
        response.setTransactionType(transaction.getTransactionType());
        response.setAmount(transaction.getAmount());
        response.setCurrency(transaction.getCurrency());
        response.setCategoryId(transaction.getCategoryId());
        response.setCategory(transaction.getCategory());
        response.setDescription(transaction.getDescription());
        response.setPaymentMethod(transaction.getPaymentMethod());
        response.setTransactionDate(
                transaction.getTransactionDate() != null
                        ? transaction.getTransactionDate().toString()
                        : null
        );
        response.setNotes(transaction.getNotes());
        response.setCreatedAt(
                transaction.getCreatedAt() != null
                        ? transaction.getCreatedAt().toString()
                        : null
        );
        response.setUpdatedAt(
                transaction.getUpdatedAt() != null
                        ? transaction.getUpdatedAt().toString()
                        : null
        );

        return response;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public TransactionType getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(TransactionType transactionType) {
        this.transactionType = transactionType;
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

    public String getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(String categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getTransactionDate() {
        return transactionDate;
    }

    public void setTransactionDate(String transactionDate) {
        this.transactionDate = transactionDate;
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
}
