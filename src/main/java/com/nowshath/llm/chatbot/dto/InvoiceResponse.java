
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.nowshath.llm.chatbot.entity.BusinessInvoice;
import com.nowshath.llm.chatbot.entity.BusinessInvoiceItem;
import com.nowshath.llm.chatbot.entity.InvoiceStatus;

/**
 * A sales invoice as returned to the client. {@code balanceDue}, {@code
 * overdue} and {@code paidPercent} are derived, and {@code status} is presented
 * as OVERDUE for a past-due, still-outstanding invoice even though the stored
 * status is left untouched.
 */
public class InvoiceResponse {

    private String invoiceId;
    private String userId;
    private String customerId;
    private String customerName;

    private String invoiceNumber;
    private LocalDate invoiceDate;
    private LocalDate dueDate;

    private BigDecimal subtotal;
    private BigDecimal discountTotal;
    private BigDecimal taxTotal;
    private BigDecimal totalAmount;
    private BigDecimal amountPaid;
    private BigDecimal balanceDue;

    private String currency;
    private InvoiceStatus status;
    private String paymentTerms;
    private String notes;

    private BigDecimal paidPercent;
    private boolean overdue;

    private List<InvoiceItemResponse> items;

    private String createdAt;
    private String updatedAt;

    public InvoiceResponse() {
    }

    public static InvoiceResponse from(
            BusinessInvoice invoice,
            String customerName,
            List<BusinessInvoiceItem> items) {

        InvoiceResponse response = new InvoiceResponse();

        response.setInvoiceId(invoice.getInvoiceId());
        response.setUserId(invoice.getUserId());
        response.setCustomerId(invoice.getCustomerId());
        response.setCustomerName(customerName);
        response.setInvoiceNumber(invoice.getInvoiceNumber());
        response.setInvoiceDate(invoice.getInvoiceDate());
        response.setDueDate(invoice.getDueDate());
        response.setSubtotal(scale(invoice.getSubtotal()));
        response.setDiscountTotal(scale(invoice.getDiscountTotal()));
        response.setTaxTotal(scale(invoice.getTaxTotal()));
        response.setTotalAmount(scale(invoice.getTotalAmount()));
        response.setAmountPaid(scale(invoice.getAmountPaid()));
        response.setCurrency(invoice.getCurrency());
        response.setPaymentTerms(invoice.getPaymentTerms());
        response.setNotes(invoice.getNotes());
        response.setCreatedAt(invoice.getCreatedAt() != null
                ? invoice.getCreatedAt().toString()
                : null);
        response.setUpdatedAt(invoice.getUpdatedAt() != null
                ? invoice.getUpdatedAt().toString()
                : null);

        BigDecimal total = nz(invoice.getTotalAmount());
        BigDecimal paid = nz(invoice.getAmountPaid());
        BigDecimal balance = total.subtract(paid).max(BigDecimal.ZERO);

        response.setBalanceDue(scale(balance));
        response.setPaidPercent(percent(paid, total));

        InvoiceStatus status = invoice.getStatus();

        boolean overdue = status != null
                && status != InvoiceStatus.CANCELLED
                && status != InvoiceStatus.DRAFT
                && balance.signum() > 0
                && invoice.getDueDate() != null
                && invoice.getDueDate().isBefore(LocalDate.now());

        response.setOverdue(overdue);
        response.setStatus(overdue ? InvoiceStatus.OVERDUE : status);

        List<InvoiceItemResponse> itemResponses = new ArrayList<>();

        if (items != null) {
            for (BusinessInvoiceItem item : items) {
                itemResponses.add(InvoiceItemResponse.from(item));
            }
        }

        response.setItems(itemResponses);

        return response;
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static BigDecimal scale(BigDecimal value) {
        return nz(value).setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal percent(BigDecimal numerator, BigDecimal denominator) {

        if (denominator == null || denominator.signum() == 0) {
            return BigDecimal.ZERO.setScale(2);
        }

        return numerator.multiply(new BigDecimal("100"))
                .divide(denominator, 2, RoundingMode.HALF_UP);
    }

    public String getInvoiceId() {
        return invoiceId;
    }

    public void setInvoiceId(String invoiceId) {
        this.invoiceId = invoiceId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public void setInvoiceNumber(String invoiceNumber) {
        this.invoiceNumber = invoiceNumber;
    }

    public LocalDate getInvoiceDate() {
        return invoiceDate;
    }

    public void setInvoiceDate(LocalDate invoiceDate) {
        this.invoiceDate = invoiceDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public BigDecimal getDiscountTotal() {
        return discountTotal;
    }

    public void setDiscountTotal(BigDecimal discountTotal) {
        this.discountTotal = discountTotal;
    }

    public BigDecimal getTaxTotal() {
        return taxTotal;
    }

    public void setTaxTotal(BigDecimal taxTotal) {
        this.taxTotal = taxTotal;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public BigDecimal getAmountPaid() {
        return amountPaid;
    }

    public void setAmountPaid(BigDecimal amountPaid) {
        this.amountPaid = amountPaid;
    }

    public BigDecimal getBalanceDue() {
        return balanceDue;
    }

    public void setBalanceDue(BigDecimal balanceDue) {
        this.balanceDue = balanceDue;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public InvoiceStatus getStatus() {
        return status;
    }

    public void setStatus(InvoiceStatus status) {
        this.status = status;
    }

    public String getPaymentTerms() {
        return paymentTerms;
    }

    public void setPaymentTerms(String paymentTerms) {
        this.paymentTerms = paymentTerms;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public BigDecimal getPaidPercent() {
        return paidPercent;
    }

    public void setPaidPercent(BigDecimal paidPercent) {
        this.paidPercent = paidPercent;
    }

    public boolean isOverdue() {
        return overdue;
    }

    public void setOverdue(boolean overdue) {
        this.overdue = overdue;
    }

    public List<InvoiceItemResponse> getItems() {
        return items;
    }

    public void setItems(List<InvoiceItemResponse> items) {
        this.items = items;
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
