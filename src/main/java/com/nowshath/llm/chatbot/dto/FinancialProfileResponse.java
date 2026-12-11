
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;

import com.nowshath.llm.chatbot.entity.AccountType;
import com.nowshath.llm.chatbot.entity.FinancialProfile;

/**
 * Response for the authenticated user's financial profile.
 *
 * When the user has not completed onboarding, {@code onboarded} is false and
 * the remaining fields are null so the frontend can route to onboarding.
 */
public class FinancialProfileResponse {

    private boolean onboarded;
    private String userId;
    private AccountType accountType;
    private String defaultCurrency;
    private BigDecimal monthlySavingsTarget;
    private BigDecimal monthlyExpenseBudget;
    private BigDecimal emergencyFundTarget;
    private String createdAt;
    private String updatedAt;

    public FinancialProfileResponse() {
    }

    /**
     * Builds an "not yet onboarded" response for a user without a profile.
     */
    public static FinancialProfileResponse notOnboarded(String userId) {
        FinancialProfileResponse response = new FinancialProfileResponse();
        response.setOnboarded(false);
        response.setUserId(userId);
        return response;
    }

    /**
     * Builds a fully populated response from a persisted profile.
     */
    public static FinancialProfileResponse from(FinancialProfile profile) {
        FinancialProfileResponse response = new FinancialProfileResponse();
        response.setOnboarded(true);
        response.setUserId(profile.getUserId());
        response.setAccountType(profile.getAccountType());
        response.setDefaultCurrency(profile.getDefaultCurrency());
        response.setMonthlySavingsTarget(profile.getMonthlySavingsTarget());
        response.setMonthlyExpenseBudget(profile.getMonthlyExpenseBudget());
        response.setEmergencyFundTarget(profile.getEmergencyFundTarget());
        response.setCreatedAt(
                profile.getCreatedAt() != null
                        ? profile.getCreatedAt().toString()
                        : null
        );
        response.setUpdatedAt(
                profile.getUpdatedAt() != null
                        ? profile.getUpdatedAt().toString()
                        : null
        );
        return response;
    }

    public boolean isOnboarded() {
        return onboarded;
    }

    public void setOnboarded(boolean onboarded) {
        this.onboarded = onboarded;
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
