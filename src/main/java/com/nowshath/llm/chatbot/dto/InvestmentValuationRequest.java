
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import jakarta.validation.constraints.Size;

/**
 * Request body for a manual valuation. Provide a per-unit price, a total value,
 * or both; the missing figure is derived from the quantity held. No market data
 * is ever fetched.
 */
public class InvestmentValuationRequest {

    private BigDecimal price;

    private BigDecimal value;

    private OffsetDateTime valuationDate;

    @Size(max = 1000, message = "Notes cannot exceed 1000 characters")
    private String notes;

    public InvestmentValuationRequest() {
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public BigDecimal getValue() {
        return value;
    }

    public void setValue(BigDecimal value) {
        this.value = value;
    }

    public OffsetDateTime getValuationDate() {
        return valuationDate;
    }

    public void setValuationDate(OffsetDateTime valuationDate) {
        this.valuationDate = valuationDate;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
