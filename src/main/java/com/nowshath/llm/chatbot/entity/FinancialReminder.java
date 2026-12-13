package com.nowshath.llm.chatbot.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * An in-app financial reminder owned by a user. Reminders are generated from the
 * user's own live financial data and de-duplicated by {@code uniqueKey}, a
 * stable key of the form "KIND:referenceId[:dueDate]" enforced by the
 * uq_financial_reminders_key unique constraint, so re-generating reminders never
 * creates duplicates. Plain POJO persisted with JdbcTemplate, mirroring the
 * existing entity convention.
 */
public class FinancialReminder {

    private String reminderId;
    private String userId;
    private ReminderCategory category;
    private String reminderType;
    private String title;
    private String description;
    private String referenceType;
    private String referenceId;
    private LocalDate dueDate;
    private BigDecimal amount;
    private String currency;
    private ReminderStatus status;
    private String uniqueKey;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private OffsetDateTime readAt;

    public FinancialReminder() {
    }

    public String getReminderId() {
        return reminderId;
    }

    public void setReminderId(String reminderId) {
        this.reminderId = reminderId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public ReminderCategory getCategory() {
        return category;
    }

    public void setCategory(ReminderCategory category) {
        this.category = category;
    }

    public String getReminderType() {
        return reminderType;
    }

    public void setReminderType(String reminderType) {
        this.reminderType = reminderType;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getReferenceType() {
        return referenceType;
    }

    public void setReferenceType(String referenceType) {
        this.referenceType = referenceType;
    }

    public String getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(String referenceId) {
        this.referenceId = referenceId;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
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

    public ReminderStatus getStatus() {
        return status;
    }

    public void setStatus(ReminderStatus status) {
        this.status = status;
    }

    public String getUniqueKey() {
        return uniqueKey;
    }

    public void setUniqueKey(String uniqueKey) {
        this.uniqueKey = uniqueKey;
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

    public OffsetDateTime getReadAt() { return readAt; }

    public void setReadAt(OffsetDateTime readAt) { this.readAt = readAt; }
}
