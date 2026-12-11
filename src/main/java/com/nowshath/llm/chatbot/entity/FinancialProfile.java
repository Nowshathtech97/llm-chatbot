
package com.nowshath.llm.chatbot.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Financial profile of a user. Holds the PERSONAL / BUSINESS account type and
 * the user's currency / savings-planner preferences. Plain POJO persisted with
 * JdbcTemplate, mirroring the existing User entity convention.
 */
public class FinancialProfile {

    private String profileId;
    private String userId;
    private AccountType accountType;
    private String defaultCurrency;
    private BigDecimal monthlySavingsTarget;
    private BigDecimal monthlyExpenseBudget;
    private BigDecimal emergencyFundTarget;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public FinancialProfile() {
    }

    public String getProfileId() {
        return profileId;
    }

    public void setProfileId(String profileId) {
        this.profileId = profileId;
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

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(OffsetDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
