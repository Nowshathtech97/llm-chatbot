
package com.nowshath.llm.chatbot.dto;

import com.nowshath.llm.chatbot.entity.AccountType;
import com.nowshath.llm.chatbot.entity.TransactionType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request body for adding a custom category. The owning user is taken from the
 * authenticated JWT, never from this body.
 */
public class TransactionCategoryRequest {

    @NotNull(message = "Account type is required")
    private AccountType accountType;

    @NotNull(message = "Transaction type is required")
    private TransactionType transactionType;

    @NotBlank(message = "Category name is required")
    @Size(max = 80, message = "Category name cannot exceed 80 characters")
    private String categoryName;

    public TransactionCategoryRequest() {
    }

    public AccountType getAccountType() {
        return accountType;
    }

    public void setAccountType(AccountType accountType) {
        this.accountType = accountType;
    }

    public TransactionType getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(TransactionType transactionType) {
        this.transactionType = transactionType;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }
}
