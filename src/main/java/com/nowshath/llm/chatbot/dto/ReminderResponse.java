package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import com.nowshath.llm.chatbot.entity.FinancialReminder;
import com.nowshath.llm.chatbot.entity.ReminderCategory;
import com.nowshath.llm.chatbot.entity.ReminderStatus;

/**
 * A reminder as returned to the client. {@code overdue} and {@code daysUntilDue}
 * are derived so the UI does not have to recompute them. {@code overdue} is true
 * only for a still-PENDING reminder whose due date is before today;
 * {@code daysUntilDue} is negative for a past due date and null when the
 * reminder has no due date.
 */
public class ReminderResponse {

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
    private String createdAt;
    private String updatedAt;
    private String readAt;

    // Derived fields.
    private boolean overdue;
    private Integer daysUntilDue;

    public ReminderResponse() {
    }

    public static ReminderResponse from(FinancialReminder reminder) {

        ReminderResponse response = new ReminderResponse();

        response.setReminderId(reminder.getReminderId());
        response.setUserId(reminder.getUserId());
        response.setCategory(reminder.getCategory());
        response.setReminderType(reminder.getReminderType());
        response.setTitle(reminder.getTitle());
        response.setDescription(reminder.getDescription());
        response.setReferenceType(reminder.getReferenceType());
        response.setReferenceId(reminder.getReferenceId());
        response.setDueDate(reminder.getDueDate());
        response.setAmount(reminder.getAmount());
        response.setCurrency(reminder.getCurrency());
        response.setStatus(reminder.getStatus());
        response.setUniqueKey(reminder.getUniqueKey());
        response.setCreatedAt(
                reminder.getCreatedAt() != null
                        ? reminder.getCreatedAt().toString()
                        : null);
        response.setUpdatedAt(
                reminder.getUpdatedAt() != null
                        ? reminder.getUpdatedAt().toString()
                        : null);
        response.setReadAt(reminder.getReadAt() == null ? null : reminder.getReadAt().toString());

        LocalDate dueBase = reminder.getDueDate();
        LocalDate today = LocalDate.now();

        boolean isPending = reminder.getStatus() == ReminderStatus.PENDING;

        response.setOverdue(
                dueBase != null && isPending && dueBase.isBefore(today));
        response.setDaysUntilDue(
                dueBase == null
                        ? null
                        : (int) ChronoUnit.DAYS.between(today, dueBase));

        return response;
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

    public String getReadAt() { return readAt; }
    public void setReadAt(String readAt) { this.readAt = readAt; }
    public boolean isRead() { return readAt != null; }
    public boolean isDueToday() { return daysUntilDue != null && daysUntilDue == 0 && status == ReminderStatus.PENDING; }

    public boolean isOverdue() {
        return overdue;
    }

    public void setOverdue(boolean overdue) {
        this.overdue = overdue;
    }

    public Integer getDaysUntilDue() {
        return daysUntilDue;
    }

    public void setDaysUntilDue(Integer daysUntilDue) {
        this.daysUntilDue = daysUntilDue;
    }
}
