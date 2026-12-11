
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Sales dashboard for the authenticated user. Aggregate totals only include
 * invoices in the primary currency; invoices in other currencies stay per
 * invoice because they cannot be summed without a real exchange rate.
 *
 * <p>{@code totalInvoiced} is revenue earned, {@code totalCollected} is cash
 * received and {@code totalOutstanding} is the remaining receivable — the three
 * are deliberately reported separately.
 */
public class ReceivablesOverviewResponse {

    private String currency;

    private int invoiceCount;
    private int draftCount;
    private int unpaidCount;
    private int partiallyPaidCount;
    private int paidCount;
    private int overdueCount;

    private BigDecimal totalInvoiced;
    private BigDecimal totalCollected;
    private BigDecimal totalOutstanding;
    private BigDecimal overdueAmount;

    private List<InvoiceResponse> invoices;
    private List<InvoiceResponse> overdueInvoices;
    private List<InvoiceResponse> upcomingInvoices;

    public ReceivablesOverviewResponse() {
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public int getInvoiceCount() {
        return invoiceCount;
    }

    public void setInvoiceCount(int invoiceCount) {
        this.invoiceCount = invoiceCount;
    }

    public int getDraftCount() {
        return draftCount;
    }

    public void setDraftCount(int draftCount) {
        this.draftCount = draftCount;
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

    public BigDecimal getTotalInvoiced() {
        return totalInvoiced;
    }

    public void setTotalInvoiced(BigDecimal totalInvoiced) {
        this.totalInvoiced = totalInvoiced;
    }

    public BigDecimal getTotalCollected() {
        return totalCollected;
    }

    public void setTotalCollected(BigDecimal totalCollected) {
        this.totalCollected = totalCollected;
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

    public List<InvoiceResponse> getInvoices() {
        return invoices;
    }

    public void setInvoices(List<InvoiceResponse> invoices) {
        this.invoices = invoices;
    }

    public List<InvoiceResponse> getOverdueInvoices() {
        return overdueInvoices;
    }

    public void setOverdueInvoices(List<InvoiceResponse> overdueInvoices) {
        this.overdueInvoices = overdueInvoices;
    }

    public List<InvoiceResponse> getUpcomingInvoices() {
        return upcomingInvoices;
    }

    public void setUpcomingInvoices(List<InvoiceResponse> upcomingInvoices) {
        this.upcomingInvoices = upcomingInvoices;
    }
}
