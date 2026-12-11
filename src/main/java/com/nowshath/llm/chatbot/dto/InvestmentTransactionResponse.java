
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.nowshath.llm.chatbot.entity.InvestmentTransaction;
import com.nowshath.llm.chatbot.entity.InvestmentTransactionType;

/** A recorded movement on an investment. */
public class InvestmentTransactionResponse {

    private String investmentTransactionId;
    private String investmentId;
    private InvestmentTransactionType transactionType;
    private BigDecimal quantity;
    private BigDecimal price;
    private BigDecimal amount;
    private BigDecimal fees;
    private String currency;
    private BigDecimal realizedPnl;
    private LocalDate transactionDate;
    private String notes;
    private String createdAt;

    public InvestmentTransactionResponse() {
    }

    public static InvestmentTransactionResponse from(
            InvestmentTransaction transaction) {

        InvestmentTransactionResponse response =
                new InvestmentTransactionResponse();

        response.setInvestmentTransactionId(
                transaction.getInvestmentTransactionId());
        response.setInvestmentId(transaction.getInvestmentId());
        response.setTransactionType(transaction.getTransactionType());
        response.setQuantity(transaction.getQuantity());
        response.setPrice(transaction.getPrice());
        response.setAmount(transaction.getAmount());
        response.setFees(transaction.getFees());
        response.setCurrency(transaction.getCurrency());
        response.setRealizedPnl(transaction.getRealizedPnl());
        response.setTransactionDate(transaction.getTransactionDate());
        response.setNotes(transaction.getNotes());
        response.setCreatedAt(transaction.getCreatedAt() != null
                ? transaction.getCreatedAt().toString()
                : null);

        return response;
    }

    public String getInvestmentTransactionId() {
        return investmentTransactionId;
    }

    public void setInvestmentTransactionId(String investmentTransactionId) {
        this.investmentTransactionId = investmentTransactionId;
    }

    public String getInvestmentId() {
        return investmentId;
    }

    public void setInvestmentId(String investmentId) {
        this.investmentId = investmentId;
    }

    public InvestmentTransactionType getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(InvestmentTransactionType transactionType) {
        this.transactionType = transactionType;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public BigDecimal getFees() {
        return fees;
    }

    public void setFees(BigDecimal fees) {
        this.fees = fees;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public BigDecimal getRealizedPnl() {
        return realizedPnl;
    }

    public void setRealizedPnl(BigDecimal realizedPnl) {
        this.realizedPnl = realizedPnl;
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

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
