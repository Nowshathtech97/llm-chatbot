
package com.nowshath.llm.chatbot.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * A manual valuation of an investment at a point in time. Valuations are always
 * user-entered; the platform never invents a market price.
 */
public class InvestmentValuation {

    private String valuationId;
    private String investmentId;
    private String userId;

    private BigDecimal price;
    private BigDecimal value;
    private OffsetDateTime valuationDate;
    private String source;
    private String notes;

    private OffsetDateTime createdAt;

    public InvestmentValuation() {
    }

    public String getValuationId() {
        return valuationId;
    }

    public void setValuationId(String valuationId) {
        this.valuationId = valuationId;
    }

    public String getInvestmentId() {
        return investmentId;
    }

    public void setInvestmentId(String investmentId) {
        this.investmentId = investmentId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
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

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
