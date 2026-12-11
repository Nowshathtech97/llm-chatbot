
package com.nowshath.llm.chatbot.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;

/**
 * Request body for generating a credit card statement for a billing period.
 * The monetary figures are computed by the service from the card's own activity
 * in the period; they are never supplied by the client.
 */
public class CreditCardStatementRequest {

    @NotNull(message = "Statement period start is required")
    private LocalDate periodStart;

    @NotNull(message = "Statement period end is required")
    private LocalDate periodEnd;

    @NotNull(message = "Statement date is required")
    private LocalDate statementDate;

    @NotNull(message = "Payment due date is required")
    private LocalDate dueDate;

    public CreditCardStatementRequest() {
    }

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public void setPeriodStart(LocalDate periodStart) {
        this.periodStart = periodStart;
    }

    public LocalDate getPeriodEnd() {
        return periodEnd;
    }

    public void setPeriodEnd(LocalDate periodEnd) {
        this.periodEnd = periodEnd;
    }

    public LocalDate getStatementDate() {
        return statementDate;
    }

    public void setStatementDate(LocalDate statementDate) {
        this.statementDate = statementDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }
}
