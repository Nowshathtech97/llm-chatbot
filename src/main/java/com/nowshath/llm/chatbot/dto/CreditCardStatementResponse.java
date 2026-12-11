
package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.nowshath.llm.chatbot.entity.CreditCardStatement;
import com.nowshath.llm.chatbot.entity.StatementStatus;

/**
 * Response representation of a credit card statement, including a derived
 * remaining balance and days overdue so the UI does not have to recompute them.
 */
public class CreditCardStatementResponse {

    private String statementId;
    private String cardId;
    private String periodStart;
    private String periodEnd;
    private String statementDate;
    private String dueDate;
    private BigDecimal openingBalance;
    private BigDecimal totalPurchases;
    private BigDecimal totalRefunds;
    private BigDecimal totalFees;
    private BigDecimal totalPayments;
    private BigDecimal closingBalance;
    private BigDecimal minimumDue;
    private BigDecimal amountPaid;
    private BigDecimal remainingDue;
    private StatementStatus status;
    private String currency;
    private long daysOverdue;

    public CreditCardStatementResponse() {
    }

    public static CreditCardStatementResponse from(
            CreditCardStatement statement,
            BigDecimal remainingDue,
            long daysOverdue) {

        CreditCardStatementResponse response =
                new CreditCardStatementResponse();

        response.setStatementId(statement.getStatementId());
        response.setCardId(statement.getCardId());
        response.setPeriodStart(dateString(statement.getPeriodStart()));
        response.setPeriodEnd(dateString(statement.getPeriodEnd()));
        response.setStatementDate(dateString(statement.getStatementDate()));
        response.setDueDate(dateString(statement.getDueDate()));
        response.setOpeningBalance(statement.getOpeningBalance());
        response.setTotalPurchases(statement.getTotalPurchases());
        response.setTotalRefunds(statement.getTotalRefunds());
        response.setTotalFees(statement.getTotalFees());
        response.setTotalPayments(statement.getTotalPayments());
        response.setClosingBalance(statement.getClosingBalance());
        response.setMinimumDue(statement.getMinimumDue());
        response.setAmountPaid(statement.getAmountPaid());
        response.setRemainingDue(remainingDue);
        response.setStatus(statement.getStatus());
        response.setCurrency(statement.getCurrency());
        response.setDaysOverdue(daysOverdue);

        return response;
    }

    private static String dateString(LocalDate date) {
        return date != null ? date.toString() : null;
    }

    public String getStatementId() {
        return statementId;
    }

    public void setStatementId(String statementId) {
        this.statementId = statementId;
    }

    public String getCardId() {
        return cardId;
    }

    public void setCardId(String cardId) {
        this.cardId = cardId;
    }

    public String getPeriodStart() {
        return periodStart;
    }

    public void setPeriodStart(String periodStart) {
        this.periodStart = periodStart;
    }

    public String getPeriodEnd() {
        return periodEnd;
    }

    public void setPeriodEnd(String periodEnd) {
        this.periodEnd = periodEnd;
    }

    public String getStatementDate() {
        return statementDate;
    }

    public void setStatementDate(String statementDate) {
        this.statementDate = statementDate;
    }

    public String getDueDate() {
        return dueDate;
    }

    public void setDueDate(String dueDate) {
        this.dueDate = dueDate;
    }

    public BigDecimal getOpeningBalance() {
        return openingBalance;
    }

    public void setOpeningBalance(BigDecimal openingBalance) {
        this.openingBalance = openingBalance;
    }

    public BigDecimal getTotalPurchases() {
        return totalPurchases;
    }

    public void setTotalPurchases(BigDecimal totalPurchases) {
        this.totalPurchases = totalPurchases;
    }

    public BigDecimal getTotalRefunds() {
        return totalRefunds;
    }

    public void setTotalRefunds(BigDecimal totalRefunds) {
        this.totalRefunds = totalRefunds;
    }

    public BigDecimal getTotalFees() {
        return totalFees;
    }

    public void setTotalFees(BigDecimal totalFees) {
        this.totalFees = totalFees;
    }

    public BigDecimal getTotalPayments() {
        return totalPayments;
    }

    public void setTotalPayments(BigDecimal totalPayments) {
        this.totalPayments = totalPayments;
    }

    public BigDecimal getClosingBalance() {
        return closingBalance;
    }

    public void setClosingBalance(BigDecimal closingBalance) {
        this.closingBalance = closingBalance;
    }

    public BigDecimal getMinimumDue() {
        return minimumDue;
    }

    public void setMinimumDue(BigDecimal minimumDue) {
        this.minimumDue = minimumDue;
    }

    public BigDecimal getAmountPaid() {
        return amountPaid;
    }

    public void setAmountPaid(BigDecimal amountPaid) {
        this.amountPaid = amountPaid;
    }

    public BigDecimal getRemainingDue() {
        return remainingDue;
    }

    public void setRemainingDue(BigDecimal remainingDue) {
        this.remainingDue = remainingDue;
    }

    public StatementStatus getStatus() {
        return status;
    }

    public void setStatus(StatementStatus status) {
        this.status = status;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public long getDaysOverdue() {
        return daysOverdue;
    }

    public void setDaysOverdue(long daysOverdue) {
        this.daysOverdue = daysOverdue;
    }
}
