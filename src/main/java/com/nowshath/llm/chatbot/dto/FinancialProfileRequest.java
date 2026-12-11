
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;

import com.nowshath.llm.chatbot.entity.AccountType;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request body for creating or updating the authenticated user's financial
 * profile. The account type is mandatory; the currency and savings-planner
 * targets are optional and default safely when omitted.
 */
public class FinancialProfileRequest {

    @NotNull(message = "Account type is required")
    private AccountType accountType;

    @Size(min = 3, max = 3,
          message = "Currency must be a 3-letter ISO 4217 code")
    private String defaultCurrency;

    @DecimalMin(value = "0.0", message = "Savings target cannot be negative")
    private BigDecimal monthlySavingsTarget;

    @DecimalMin(value = "0.0", message = "Expense budget cannot be negative")
    private BigDecimal monthlyExpenseBudget;

    @DecimalMin(value = "0.0", message = "Emergency fund target cannot be negative")
    private BigDecimal emergencyFundTarget;

    public FinancialProfileRequest() {
    }

    public AccountType getAccountType() {
        return accountType;
    }

    public void setAccountType(AccountType accountType) {
        this.accountType = accountType;
    }

    public String getDefaultCurrency() {
        return defaultCurrency;
    }

    public void setDefaultCurrency(String defaultCurrency) {
        this.defaultCurrency = defaultCurrency;
    }

    public BigDecimal getMonthlySavingsTarget() {
        return monthlySavingsTarget;
    }

    public void setMonthlySavingsTarget(BigDecimal monthlySavingsTarget) {
        this.monthlySavingsTarget = monthlySavingsTarget;
    }

    public BigDecimal getMonthlyExpenseBudget() {
        return monthlyExpenseBudget;
    }

    public void setMonthlyExpenseBudget(BigDecimal monthlyExpenseBudget) {
        this.monthlyExpenseBudget = monthlyExpenseBudget;
    }

    public BigDecimal getEmergencyFundTarget() {
        return emergencyFundTarget;
    }

    public void setEmergencyFundTarget(BigDecimal emergencyFundTarget) {
        this.emergencyFundTarget = emergencyFundTarget;
    }
}
