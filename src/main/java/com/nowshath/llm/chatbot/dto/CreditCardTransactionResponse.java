
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;

import com.nowshath.llm.chatbot.entity.CreditCardTransaction;
import com.nowshath.llm.chatbot.entity.CreditCardTransactionType;

/**
 * Response representation of a credit card activity row.
 */
public class CreditCardTransactionResponse {

    private String ccTransactionId;
    private String cardId;
    private CreditCardTransactionType transactionType;
    private String description;
    private BigDecimal amount;
    private String currency;
    private String category;
    private String transactionDate;
    private String notes;
    private String statementId;
    private boolean affectsOutstanding;
    private String createdAt;

    public CreditCardTransactionResponse() {
    }

    public static CreditCardTransactionResponse from(
            CreditCardTransaction transaction) {

        CreditCardTransactionResponse response =
                new CreditCardTransactionResponse();

        response.setCcTransactionId(transaction.getCcTransactionId());
        response.setCardId(transaction.getCardId());
        response.setTransactionType(transaction.getTransactionType());
        response.setDescription(transaction.getDescription());
        response.setAmount(transaction.getAmount());
        response.setCurrency(transaction.getCurrency());
        response.setCategory(transaction.getCategory());
        response.setTransactionDate(
                transaction.getTransactionDate() != null
                        ? transaction.getTransactionDate().toString()
                        : null
        );
        response.setNotes(transaction.getNotes());
        response.setStatementId(transaction.getStatementId());
        response.setAffectsOutstanding(switch (transaction.getTransactionType()) {
            case PURCHASE, REFUND, FEE, INTEREST, ADJUSTMENT -> true;
            case BILL_PAYMENT -> false;
        });
        response.setCreatedAt(
                transaction.getCreatedAt() != null
                        ? transaction.getCreatedAt().toString()
                        : null
        );

        return response;
    }

    public String getCcTransactionId() {
        return ccTransactionId;
    }

    public void setCcTransactionId(String ccTransactionId) {
        this.ccTransactionId = ccTransactionId;
    }

    public String getCardId() {
        return cardId;
    }

    public void setCardId(String cardId) {
        this.cardId = cardId;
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

    public String getStatementId() {
        return statementId;
    }

    public void setStatementId(String statementId) {
        this.statementId = statementId;
    }

    public boolean isAffectsOutstanding() {
        return affectsOutstanding;
    }

    public void setAffectsOutstanding(boolean affectsOutstanding) {
        this.affectsOutstanding = affectsOutstanding;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
