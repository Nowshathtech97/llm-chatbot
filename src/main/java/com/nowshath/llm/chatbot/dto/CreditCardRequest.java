
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;

import com.nowshath.llm.chatbot.entity.CardNetwork;
import com.nowshath.llm.chatbot.entity.CardStatus;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request body for registering or editing a credit card. Only the last four
 * digits are accepted — full numbers, CVV and PIN are never collected.
 */
public class CreditCardRequest {

    @NotBlank(message = "Card name is required")
    @Size(max = 80, message = "Card name cannot exceed 80 characters")
    private String cardName;

    @NotBlank(message = "Bank name is required")
    @Size(max = 80, message = "Bank name cannot exceed 80 characters")
    private String bankName;

    @Size(max = 80, message = "Nickname cannot exceed 80 characters")
    private String nickname;

    @NotBlank(message = "Last four digits are required")
    @Pattern(regexp = "\\d{4}", message = "Provide exactly the last 4 digits")
    private String last4;

    @NotNull(message = "Card network is required")
    private CardNetwork network;

    @NotNull(message = "Credit limit is required")
    @DecimalMin(value = "0.0", inclusive = false,
                message = "Credit limit must be greater than zero")
    private BigDecimal creditLimit;

    @NotNull(message = "Statement generation day is required")
    @Min(value = 1, message = "Day must be between 1 and 28")
    @Max(value = 28, message = "Day must be between 1 and 28")
    private Integer billingDay;

    @NotNull(message = "Payment due day is required")
    @Min(value = 1, message = "Day must be between 1 and 28")
    @Max(value = 28, message = "Day must be between 1 and 28")
    private Integer paymentDueDay;

    @DecimalMin(value = "0.0", message = "Minimum due percent cannot be negative")
    @DecimalMax(value = "100.0", message = "Minimum due percent cannot exceed 100")
    private BigDecimal minDuePercent;

    @Size(min = 3, max = 3,
          message = "Currency must be a 3-letter ISO 4217 code")
    private String currency;

    private CardStatus status;

    @Size(max = 1000, message = "Notes cannot exceed 1000 characters")
    private String notes;

    public CreditCardRequest() {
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
}
