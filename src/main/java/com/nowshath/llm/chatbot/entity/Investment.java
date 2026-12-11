
package com.nowshath.llm.chatbot.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * An investment holding tracked by a user.
 *
 * <p>Cost basis uses the weighted-average method: {@code quantity} is the units
 * currently held, {@code avgCost} the weighted average cost per unit and
 * {@code investedAmount} the total cost basis of those units. Valuation is
 * always entered manually — no market price is ever fabricated.
 */
public class Investment {

    private String investmentId;
    private String userId;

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

    private String notes;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public Investment() {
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

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(OffsetDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
