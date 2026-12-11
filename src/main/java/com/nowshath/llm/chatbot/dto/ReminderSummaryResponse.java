package com.nowshath.llm.chatbot.dto;

import java.util.List;

/**
 * Convenience summary of the user's in-app reminders: how many are still
 * pending, how many of those are already overdue (pending with a due date
 * before today) and how many are due soon (pending and due within seven days).
 */
public class ReminderSummaryResponse {

    private int totalPending;
    private int overdueCount;
    private int dueSoonCount;

    private List<ReminderResponse> reminders;

    public ReminderSummaryResponse() {
    }

    public int getTotalPending() {
        return totalPending;
    }

    public void setTotalPending(int totalPending) {
        this.totalPending = totalPending;
    }

    public int getOverdueCount() {
        return overdueCount;
    }

    public void setOverdueCount(int overdueCount) {
        this.overdueCount = overdueCount;
    }

    public int getDueSoonCount() {
        return dueSoonCount;
    }

    public void setDueSoonCount(int dueSoonCount) {
        this.dueSoonCount = dueSoonCount;
    }

    public List<ReminderResponse> getReminders() {
        return reminders;
    }

    public void setReminders(List<ReminderResponse> reminders) {
        this.reminders = reminders;
    }
}
