
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.nowshath.llm.chatbot.entity.AssetType;

/**
 * An investment holding with its cost basis (weighted average) and the latest
 * manual valuation. Unrealised P&amp;L compares the current value with the cost
 * basis of the units held.
 */
public class InvestmentResponse {

    private String investmentId;
    private String name;
    private AssetType assetType;
    private String platform;
    private String symbol;
    private String currency;

    private BigDecimal quantity;
    private BigDecimal avgCost;
    private BigDecimal investedAmount;
    private BigDecimal realizedPnl;

    private BigDecimal currentPrice;
    private BigDecimal currentValue;
    private OffsetDateTime valuationDate;
    private String valuationSource;

    private BigDecimal unrealizedPnl;
    private BigDecimal unrealizedPnlPercent;

    private String notes;
    private String createdAt;
    private String updatedAt;

    public InvestmentResponse() {
    }

    public String getInvestmentId() {
        return investmentId;
    }

    public void setInvestmentId(String investmentId) {
        this.investmentId = investmentId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public AssetType getAssetType() {
        return assetType;
    }

    public void setAssetType(AssetType assetType) {
        this.assetType = assetType;
    }

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getAvgCost() {
        return avgCost;
    }

    public void setAvgCost(BigDecimal avgCost) {
        this.avgCost = avgCost;
    }

    public BigDecimal getInvestedAmount() {
        return investedAmount;
    }

    public void setInvestedAmount(BigDecimal investedAmount) {
        this.investedAmount = investedAmount;
    }

    public BigDecimal getRealizedPnl() {
        return realizedPnl;
    }

    public void setRealizedPnl(BigDecimal realizedPnl) {
        this.realizedPnl = realizedPnl;
    }

    public BigDecimal getCurrentPrice() {
        return currentPrice;
    }

    public void setCurrentPrice(BigDecimal currentPrice) {
        this.currentPrice = currentPrice;
    }

    public BigDecimal getCurrentValue() {
        return currentValue;
    }

    public void setCurrentValue(BigDecimal currentValue) {
        this.currentValue = currentValue;
    }

    public OffsetDateTime getValuationDate() {
        return valuationDate;
    }

    public void setValuationDate(OffsetDateTime valuationDate) {
        this.valuationDate = valuationDate;
    }

    public String getValuationSource() {
        return valuationSource;
    }

    public void setValuationSource(String valuationSource) {
        this.valuationSource = valuationSource;
    }

    public BigDecimal getUnrealizedPnl() {
        return unrealizedPnl;
    }

    public void setUnrealizedPnl(BigDecimal unrealizedPnl) {
        this.unrealizedPnl = unrealizedPnl;
    }

    public BigDecimal getUnrealizedPnlPercent() {
        return unrealizedPnlPercent;
    }

    public void setUnrealizedPnlPercent(BigDecimal unrealizedPnlPercent) {
        this.unrealizedPnlPercent = unrealizedPnlPercent;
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

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }
}
