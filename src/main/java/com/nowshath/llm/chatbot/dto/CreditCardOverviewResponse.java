
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Aggregate credit card dashboard for the authenticated user. Outstanding,
 * statement balance, available credit and minimum due are separate concepts and
 * are reported separately rather than assumed to be equal.
 *
 * All totals are expressed in one currency; cards in other currencies are
 * listed individually and never summed into these totals.
 */
public class CreditCardOverviewResponse {

    private String currency;

    private BigDecimal totalCreditLimit;
    private BigDecimal totalOutstanding;
    private BigDecimal totalAvailableCredit;
    private BigDecimal overallUtilizationPercent;
    private BigDecimal totalMinimumDue;
    private BigDecimal totalAmountDue;

    private int cardCount;
    private int activeCardCount;
    private int highUtilizationCardCount;
    private int upcomingBillCount;
    private int overdueBillCount;

    private List<CreditCardResponse> cards;
    private List<CreditCardStatementResponse> upcomingBills;
    private List<CreditCardStatementResponse> overdueBills;

    public CreditCardOverviewResponse() {
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public BigDecimal getTotalCreditLimit() {
        return totalCreditLimit;
    }

    public void setTotalCreditLimit(BigDecimal totalCreditLimit) {
        this.totalCreditLimit = totalCreditLimit;
    }

    public BigDecimal getTotalOutstanding() {
        return totalOutstanding;
    }

    public void setTotalOutstanding(BigDecimal totalOutstanding) {
        this.totalOutstanding = totalOutstanding;
    }

    public BigDecimal getTotalAvailableCredit() {
        return totalAvailableCredit;
    }

    public void setTotalAvailableCredit(BigDecimal totalAvailableCredit) {
        this.totalAvailableCredit = totalAvailableCredit;
    }

    public BigDecimal getOverallUtilizationPercent() {
        return overallUtilizationPercent;
    }

    public void setOverallUtilizationPercent(BigDecimal overallUtilizationPercent) {
        this.overallUtilizationPercent = overallUtilizationPercent;
    }

    public BigDecimal getTotalMinimumDue() {
        return totalMinimumDue;
    }

    public void setTotalMinimumDue(BigDecimal totalMinimumDue) {
        this.totalMinimumDue = totalMinimumDue;
    }

    public BigDecimal getTotalAmountDue() {
        return totalAmountDue;
    }

    public void setTotalAmountDue(BigDecimal totalAmountDue) {
        this.totalAmountDue = totalAmountDue;
    }

    public int getCardCount() {
        return cardCount;
    }

    public void setCardCount(int cardCount) {
        this.cardCount = cardCount;
    }

    public int getActiveCardCount() {
        return activeCardCount;
    }

    public void setActiveCardCount(int activeCardCount) {
        this.activeCardCount = activeCardCount;
    }

    public int getHighUtilizationCardCount() {
        return highUtilizationCardCount;
    }

    public void setHighUtilizationCardCount(int highUtilizationCardCount) {
        this.highUtilizationCardCount = highUtilizationCardCount;
    }

    public int getUpcomingBillCount() {
        return upcomingBillCount;
    }

    public void setUpcomingBillCount(int upcomingBillCount) {
        this.upcomingBillCount = upcomingBillCount;
    }

    public int getOverdueBillCount() {
        return overdueBillCount;
    }

    public void setOverdueBillCount(int overdueBillCount) {
        this.overdueBillCount = overdueBillCount;
    }

    public List<CreditCardResponse> getCards() {
        return cards;
    }

    public void setCards(List<CreditCardResponse> cards) {
        this.cards = cards;
    }

    public List<CreditCardStatementResponse> getUpcomingBills() {
        return upcomingBills;
    }

    public void setUpcomingBills(List<CreditCardStatementResponse> upcomingBills) {
        this.upcomingBills = upcomingBills;
    }

    public List<CreditCardStatementResponse> getOverdueBills() {
        return overdueBills;
    }

    public void setOverdueBills(List<CreditCardStatementResponse> overdueBills) {
        this.overdueBills = overdueBills;
    }
}
