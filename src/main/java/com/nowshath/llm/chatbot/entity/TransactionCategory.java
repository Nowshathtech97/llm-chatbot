
package com.nowshath.llm.chatbot.entity;

import java.time.OffsetDateTime;

/**
 * An income or expense category. When {@code userId} is null the category is
 * system-defined and shared by every user; otherwise it is a custom category
 * owned by that user. Categories are scoped to an account type (PERSONAL /
 * BUSINESS) and a transaction type (INCOME / EXPENSE).
 */
public class TransactionCategory {

    private String categoryId;
    private String userId;
    private AccountType accountType;
    private String categoryName;
    private TransactionType transactionType;
    private OffsetDateTime createdAt;

    public TransactionCategory() {
    }

    public String getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(String categoryId) {
        this.categoryId = categoryId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public AccountType getAccountType() {
        return accountType;
    }

    public void setAccountType(AccountType accountType) {
        this.accountType = accountType;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public TransactionType getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(TransactionType transactionType) {
        this.transactionType = transactionType;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
