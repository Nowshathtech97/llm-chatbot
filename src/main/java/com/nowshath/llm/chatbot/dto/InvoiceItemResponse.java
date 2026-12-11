
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;

import com.nowshath.llm.chatbot.entity.BusinessInvoiceItem;

/** One invoice line as returned to the client. */
public class InvoiceItemResponse {

    private String itemId;
    private String invoiceId;
    private int position;
    private String description;
    private BigDecimal quantity;
    private BigDecimal unitPrice;
    private BigDecimal discount;
    private BigDecimal taxPercent;
    private BigDecimal lineTotal;

    public InvoiceItemResponse() {
    }

    public static InvoiceItemResponse from(BusinessInvoiceItem item) {

        InvoiceItemResponse response = new InvoiceItemResponse();

        response.setItemId(item.getItemId());
        response.setInvoiceId(item.getInvoiceId());
        response.setPosition(item.getPosition());
        response.setDescription(item.getDescription());
        response.setQuantity(item.getQuantity());
        response.setUnitPrice(item.getUnitPrice());
        response.setDiscount(item.getDiscount());
        response.setTaxPercent(item.getTaxPercent());
        response.setLineTotal(item.getLineTotal());

        return response;
    }

    public String getItemId() {
        return itemId;
    }

    public void setItemId(String itemId) {
        this.itemId = itemId;
    }

    public String getInvoiceId() {
        return invoiceId;
    }

    public void setInvoiceId(String invoiceId) {
        this.invoiceId = invoiceId;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public BigDecimal getDiscount() {
        return discount;
    }

    public void setDiscount(BigDecimal discount) {
        this.discount = discount;
    }

    public BigDecimal getTaxPercent() {
        return taxPercent;
    }

    public void setTaxPercent(BigDecimal taxPercent) {
        this.taxPercent = taxPercent;
    }

    public BigDecimal getLineTotal() {
        return lineTotal;
    }

    public void setLineTotal(BigDecimal lineTotal) {
        this.lineTotal = lineTotal;
    }
}
