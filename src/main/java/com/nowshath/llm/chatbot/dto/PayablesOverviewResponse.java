
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Payables dashboard for the authenticated user. Aggregate totals only include
 * bills in the primary currency; bills in other currencies stay per bill
 * because they cannot be summed without a real exchange rate.
 */
public class PayablesOverviewResponse {

    private String currency;

    private int billCount;
    private int unpaidCount;
    private int partiallyPaidCount;
    private int paidCount;
    private int overdueCount;

    private BigDecimal totalBilled;
    private BigDecimal totalPaid;
    private BigDecimal totalOutstanding;
    private BigDecimal overdueAmount;

    private List<BusinessBillResponse> bills;
    private List<BusinessBillResponse> overdueBills;
    private List<BusinessBillResponse> upcomingBills;

    public PayablesOverviewResponse() {
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public int getBillCount() {
        return billCount;
    }

    public void setBillCount(int billCount) {
        this.billCount = billCount;
    }

    public int getUnpaidCount() {
        return unpaidCount;
    }

    public void setUnpaidCount(int unpaidCount) {
        this.unpaidCount = unpaidCount;
    }

    public int getPartiallyPaidCount() {
        return partiallyPaidCount;
    }

    public void setPartiallyPaidCount(int partiallyPaidCount) {
        this.partiallyPaidCount = partiallyPaidCount;
    }

    public int getPaidCount() {
        return paidCount;
    }

    public void setPaidCount(int paidCount) {
        this.paidCount = paidCount;
    }

    public int getOverdueCount() {
        return overdueCount;
    }

    public void setOverdueCount(int overdueCount) {
        this.overdueCount = overdueCount;
    }

    public BigDecimal getTotalBilled() {
        return totalBilled;
    }

    public void setTotalBilled(BigDecimal totalBilled) {
        this.totalBilled = totalBilled;
    }

    public BigDecimal getTotalPaid() {
        return totalPaid;
    }

    public void setTotalPaid(BigDecimal totalPaid) {
        this.totalPaid = totalPaid;
    }

    public BigDecimal getTotalOutstanding() {
        return totalOutstanding;
    }

    public void setTotalOutstanding(BigDecimal totalOutstanding) {
        this.totalOutstanding = totalOutstanding;
    }

    public BigDecimal getOverdueAmount() {
        return overdueAmount;
    }

    public void setOverdueAmount(BigDecimal overdueAmount) {
        this.overdueAmount = overdueAmount;
    }

    public List<BusinessBillResponse> getBills() {
        return bills;
    }

    public void setBills(List<BusinessBillResponse> bills) {
        this.bills = bills;
    }

    public List<BusinessBillResponse> getOverdueBills() {
        return overdueBills;
    }

    public void setOverdueBills(List<BusinessBillResponse> overdueBills) {
        this.overdueBills = overdueBills;
    }

    public List<BusinessBillResponse> getUpcomingBills() {
        return upcomingBills;
    }

    public void setUpcomingBills(List<BusinessBillResponse> upcomingBills) {
        this.upcomingBills = upcomingBills;
    }
}
