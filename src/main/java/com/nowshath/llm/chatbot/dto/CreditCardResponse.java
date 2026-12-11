
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;

import com.nowshath.llm.chatbot.entity.CardNetwork;
import com.nowshath.llm.chatbot.entity.CardStatus;

/**
 * A credit card with its derived figures. {@code outstanding}, available credit
 * and utilisation are computed by the service from the card's own activity and
 * are deliberately distinct from the statement balance and the minimum due.
 */
public class CreditCardResponse {

    private String cardId;
    private String cardName;
    private String bankName;
    private String nickname;
    private String last4;
    private CardNetwork network;
    private BigDecimal creditLimit;
    private Integer billingDay;
    private Integer paymentDueDay;
    private BigDecimal minDuePercent;
    private String currency;
    private CardStatus status;
    private String notes;
    private String createdAt;
    private String updatedAt;

    // Derived, per-card figures.
    private BigDecimal outstanding;
    private BigDecimal availableCredit;
    private BigDecimal utilizationPercent;
    private BigDecimal statementBalance;
    private BigDecimal minimumDue;
    private boolean highUtilization;

    public CreditCardResponse() {
    }

    public String getCardId() {
        return cardId;
    }

    public void setCardId(String cardId) {
        this.cardId = cardId;
    }

    public String getCardName() {
        return cardName;
    }

    public void setCardName(String cardName) {
        this.cardName = cardName;
    }

    public String getBankName() {
        return bankName;
    }

    public void setBankName(String bankName) {
        this.bankName = bankName;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getLast4() {
        return last4;
    }

    public void setLast4(String last4) {
        this.last4 = last4;
    }

    public CardNetwork getNetwork() {
        return network;
    }

    public void setNetwork(CardNetwork network) {
        this.network = network;
    }

    public BigDecimal getCreditLimit() {
        return creditLimit;
    }

    public void setCreditLimit(BigDecimal creditLimit) {
        this.creditLimit = creditLimit;
    }

    public Integer getBillingDay() {
        return billingDay;
    }

    public void setBillingDay(Integer billingDay) {
        this.billingDay = billingDay;
    }

    public Integer getPaymentDueDay() {
        return paymentDueDay;
    }

    public void setPaymentDueDay(Integer paymentDueDay) {
        this.paymentDueDay = paymentDueDay;
    }

    public BigDecimal getMinDuePercent() {
        return minDuePercent;
    }

    public void setMinDuePercent(BigDecimal minDuePercent) {
        this.minDuePercent = minDuePercent;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public CardStatus getStatus() {
        return status;
    }

    public void setStatus(CardStatus status) {
        this.status = status;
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

    public BigDecimal getOutstanding() {
        return outstanding;
    }

    public void setOutstanding(BigDecimal outstanding) {
        this.outstanding = outstanding;
    }

    public BigDecimal getAvailableCredit() {
        return availableCredit;
    }

    public void setAvailableCredit(BigDecimal availableCredit) {
        this.availableCredit = availableCredit;
    }

    public BigDecimal getUtilizationPercent() {
        return utilizationPercent;
    }

    public void setUtilizationPercent(BigDecimal utilizationPercent) {
        this.utilizationPercent = utilizationPercent;
    }

    public BigDecimal getStatementBalance() {
        return statementBalance;
    }

    public void setStatementBalance(BigDecimal statementBalance) {
        this.statementBalance = statementBalance;
    }

    public BigDecimal getMinimumDue() {
        return minimumDue;
    }

    public void setMinimumDue(BigDecimal minimumDue) {
        this.minimumDue = minimumDue;
    }

    public boolean isHighUtilization() {
        return highUtilization;
    }

    public void setHighUtilization(boolean highUtilization) {
        this.highUtilization = highUtilization;
    }
}
