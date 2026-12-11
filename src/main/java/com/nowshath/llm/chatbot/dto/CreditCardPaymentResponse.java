
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;

import com.nowshath.llm.chatbot.entity.CreditCardPayment;
import com.nowshath.llm.chatbot.entity.PaymentMethod;

/**
 * Response representation of a credit card bill payment.
 */
public class CreditCardPaymentResponse {

    private String paymentId;
    private String cardId;
    private String statementId;
    private BigDecimal amount;
    private String currency;
    private String paymentDate;
    private PaymentMethod paymentMethod;
    private String reference;
    private String notes;
    private String createdAt;

    public CreditCardPaymentResponse() {
    }

    public static CreditCardPaymentResponse from(CreditCardPayment payment) {

        CreditCardPaymentResponse response = new CreditCardPaymentResponse();

        response.setPaymentId(payment.getPaymentId());
        response.setCardId(payment.getCardId());
        response.setStatementId(payment.getStatementId());
        response.setAmount(payment.getAmount());
        response.setCurrency(payment.getCurrency());
        response.setPaymentDate(
                payment.getPaymentDate() != null
                        ? payment.getPaymentDate().toString()
                        : null
        );
        response.setPaymentMethod(payment.getPaymentMethod());
        response.setReference(payment.getReference());
        response.setNotes(payment.getNotes());
        response.setCreatedAt(
                payment.getCreatedAt() != null
                        ? payment.getCreatedAt().toString()
                        : null
        );

        return response;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(String paymentId) {
        this.paymentId = paymentId;
    }

    public String getCardId() {
        return cardId;
    }

    public void setCardId(String cardId) {
        this.cardId = cardId;
    }

    public String getStatementId() {
        return statementId;
    }

    public void setStatementId(String statementId) {
        this.statementId = statementId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(String paymentDate) {
        this.paymentDate = paymentDate;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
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
