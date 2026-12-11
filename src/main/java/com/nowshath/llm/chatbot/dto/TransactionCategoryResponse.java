
package com.nowshath.llm.chatbot.dto;

import com.nowshath.llm.chatbot.entity.AccountType;
import com.nowshath.llm.chatbot.entity.TransactionCategory;
import com.nowshath.llm.chatbot.entity.TransactionType;

/**
 * Response representation of a category. {@code system} is true for shared,
 * platform-defined categories and false for the user's own custom categories.
 */
public class TransactionCategoryResponse {

    private String categoryId;
    private AccountType accountType;
    private String categoryName;
    private TransactionType transactionType;
    private boolean system;
    private String createdAt;

    public TransactionCategoryResponse() {
    }

    public static TransactionCategoryResponse from(
            TransactionCategory category) {

        TransactionCategoryResponse response =
                new TransactionCategoryResponse();

        response.setCategoryId(category.getCategoryId());
        response.setAccountType(category.getAccountType());
        response.setCategoryName(category.getCategoryName());
        response.setTransactionType(category.getTransactionType());
        response.setSystem(category.getUserId() == null);
        response.setCreatedAt(
                category.getCreatedAt() != null
                        ? category.getCreatedAt().toString()
                        : null
        );

        return response;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(String categoryId) {
        this.categoryId = categoryId;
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

    public boolean isSystem() {
        return system;
    }

    public void setSystem(boolean system) {
        this.system = system;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
