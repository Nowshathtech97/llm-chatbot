
package com.nowshath.llm.chatbot.repository;

import java.time.LocalDate;

import com.nowshath.llm.chatbot.entity.PaymentMethod;
import com.nowshath.llm.chatbot.entity.TransactionType;

/**
 * Optional filters for listing transactions. Any field left {@code null} (or
 * blank, for the string fields) is ignored. The owning user is never part of
 * this object — it always comes from the authenticated JWT.
 */
public class TransactionFilter {

    private TransactionType transactionType;
    private String categoryId;
    private String category;
    private String currency;
    private PaymentMethod paymentMethod;
    private LocalDate startDate;
    private LocalDate endDate;
    private String search;

    public TransactionFilter() {
    }

    public TransactionType getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(TransactionType transactionType) {
        this.transactionType = transactionType;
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

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public String getSearch() {
        return search;
    }

    public void setSearch(String search) {
        this.search = search;
    }
}
