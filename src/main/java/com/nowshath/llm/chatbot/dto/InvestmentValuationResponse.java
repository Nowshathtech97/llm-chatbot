
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.nowshath.llm.chatbot.entity.InvestmentValuation;

/** A manual valuation of an investment. */
public class InvestmentValuationResponse {

    private String valuationId;
    private String investmentId;
    private BigDecimal price;
    private BigDecimal value;
    private OffsetDateTime valuationDate;
    private String source;
    private String notes;
    private String createdAt;

    public InvestmentValuationResponse() {
    }

    public static InvestmentValuationResponse from(
            InvestmentValuation valuation) {

        InvestmentValuationResponse response = new InvestmentValuationResponse();

        response.setValuationId(valuation.getValuationId());
        response.setInvestmentId(valuation.getInvestmentId());
        response.setPrice(valuation.getPrice());
        response.setValue(valuation.getValue());
        response.setValuationDate(valuation.getValuationDate());
        response.setSource(valuation.getSource());
        response.setNotes(valuation.getNotes());
        response.setCreatedAt(valuation.getCreatedAt() != null
                ? valuation.getCreatedAt().toString()
                : null);

        return response;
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

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
