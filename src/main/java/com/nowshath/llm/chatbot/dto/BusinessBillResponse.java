
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

import com.nowshath.llm.chatbot.entity.BillStatus;
import com.nowshath.llm.chatbot.entity.BusinessBill;

/**
 * A supplier bill as returned to the client. {@code balanceDue} and {@code
 * overdue} are derived, and {@code status} is presented as OVERDUE for a
 * past-due, still-unsettled bill even though the stored status is untouched.
 */
public class BusinessBillResponse {

    private String billId;
    private String userId;
    private String supplierId;
    private String supplierName;

    private String billNumber;
    private LocalDate billDate;
    private LocalDate dueDate;

    private BigDecimal amount;
    private BigDecimal amountPaid;
    private BigDecimal balanceDue;

    private String currency;
    private String category;
    private BillStatus status;
    private String notes;

    private boolean overdue;

    private String createdAt;
    private String updatedAt;

    public BusinessBillResponse() {
    }

    public static BusinessBillResponse from(
            BusinessBill bill,
            String supplierName) {

        BusinessBillResponse response = new BusinessBillResponse();

        response.setBillId(bill.getBillId());
        response.setUserId(bill.getUserId());
        response.setSupplierId(bill.getSupplierId());
        response.setSupplierName(supplierName);
        response.setBillNumber(bill.getBillNumber());
        response.setBillDate(bill.getBillDate());
        response.setDueDate(bill.getDueDate());
        response.setAmount(scale(bill.getAmount()));
        response.setAmountPaid(scale(bill.getAmountPaid()));
        response.setCurrency(bill.getCurrency());
        response.setCategory(bill.getCategory());
        response.setNotes(bill.getNotes());
        response.setCreatedAt(bill.getCreatedAt() != null
                ? bill.getCreatedAt().toString()
                : null);
        response.setUpdatedAt(bill.getUpdatedAt() != null
                ? bill.getUpdatedAt().toString()
                : null);

        BigDecimal total = nz(bill.getAmount());
        BigDecimal paid = nz(bill.getAmountPaid());
        BigDecimal balance = total.subtract(paid).max(BigDecimal.ZERO);

        response.setBalanceDue(scale(balance));

        BillStatus status = bill.getStatus();

        boolean overdue = status != null
                && status != BillStatus.PAID
                && balance.signum() > 0
                && bill.getDueDate() != null
                && bill.getDueDate().isBefore(LocalDate.now());

        response.setOverdue(overdue);
        response.setStatus(overdue ? BillStatus.OVERDUE : status);

        return response;
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static BigDecimal scale(BigDecimal value) {
        return nz(value).setScale(2, RoundingMode.HALF_UP);
    }

    public String getBillId() {
        return billId;
    }

    public void setBillId(String billId) {
        this.billId = billId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(String supplierId) {
        this.supplierId = supplierId;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public void setSupplierName(String supplierName) {
        this.supplierName = supplierName;
    }

    public String getBillNumber() {
        return billNumber;
    }

    public void setBillNumber(String billNumber) {
        this.billNumber = billNumber;
    }

    public LocalDate getBillDate() {
        return billDate;
    }

    public void setBillDate(LocalDate billDate) {
        this.billDate = billDate;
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

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BillStatus getStatus() {
        return status;
    }

    public void setStatus(BillStatus status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public boolean isOverdue() {
        return overdue;
    }

    public void setOverdue(boolean overdue) {
        this.overdue = overdue;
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
