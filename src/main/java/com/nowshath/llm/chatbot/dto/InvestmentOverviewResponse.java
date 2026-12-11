
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Investment dashboard for the authenticated user. Aggregate totals only include
 * holdings in the primary currency; holdings in other currencies stay per-holding
 * because they cannot be summed without a real exchange rate.
 */
public class InvestmentOverviewResponse {

    private String currency;

    private int investmentCount;

    private BigDecimal totalInvested;
    private BigDecimal totalCurrentValue;
    private BigDecimal totalUnrealizedPnl;
    private BigDecimal totalUnrealizedPnlPercent;
    private BigDecimal totalRealizedPnl;

    private List<AssetAllocationResponse> allocations;
    private List<InvestmentResponse> investments;

    public InvestmentOverviewResponse() {
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public int getInvestmentCount() {
        return investmentCount;
    }

    public void setInvestmentCount(int investmentCount) {
        this.investmentCount = investmentCount;
    }

    public BigDecimal getTotalInvested() {
        return totalInvested;
    }

    public void setTotalInvested(BigDecimal totalInvested) {
        this.totalInvested = totalInvested;
    }

    public BigDecimal getTotalCurrentValue() {
        return totalCurrentValue;
    }

    public void setTotalCurrentValue(BigDecimal totalCurrentValue) {
        this.totalCurrentValue = totalCurrentValue;
    }

    public BigDecimal getTotalUnrealizedPnl() {
        return totalUnrealizedPnl;
    }

    public void setTotalUnrealizedPnl(BigDecimal totalUnrealizedPnl) {
        this.totalUnrealizedPnl = totalUnrealizedPnl;
    }

    public BigDecimal getTotalUnrealizedPnlPercent() {
        return totalUnrealizedPnlPercent;
    }

    public void setTotalUnrealizedPnlPercent(BigDecimal totalUnrealizedPnlPercent) {
        this.totalUnrealizedPnlPercent = totalUnrealizedPnlPercent;
    }

    public BigDecimal getTotalRealizedPnl() {
        return totalRealizedPnl;
    }

    public void setTotalRealizedPnl(BigDecimal totalRealizedPnl) {
        this.totalRealizedPnl = totalRealizedPnl;
    }

    public List<AssetAllocationResponse> getAllocations() {
        return allocations;
    }

    public void setAllocations(List<AssetAllocationResponse> allocations) {
        this.allocations = allocations;
    }

    public List<InvestmentResponse> getInvestments() {
        return investments;
    }

    public void setInvestments(List<InvestmentResponse> investments) {
        this.investments = investments;
    }
}
