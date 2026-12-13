package com.nowshath.llm.chatbot.dto;

import java.math.BigDecimal;
import java.util.List;

/** Structured, single-currency summaries from Phase 5 modules. */
public record FinancialModuleReports(
        List<CardReport> cards,
        List<LoanReport> loans,
        List<InvestmentReport> investments,
        BusinessReport business) {
    public record CardReport(String cardId, String cardName, String currency, BigDecimal periodSpend,
            BigDecimal periodRefunds, BigDecimal periodPayments, BigDecimal fees,
            BigDecimal outstanding, BigDecimal creditLimit, BigDecimal utilizationPercent) { }
    public record LoanReport(String loanId, String loanName, String currency, BigDecimal outstandingPrincipal,
            BigDecimal periodPayments, BigDecimal periodPrincipal, BigDecimal periodInterest,
            int remainingInstallments) { }
    public record InvestmentReport(String investmentId, String name, String currency, BigDecimal contributions,
            BigDecimal currentManualValuation, BigDecimal realizedProfitLoss,
            BigDecimal unrealizedProfitLoss) { }
    public record BusinessReport(String currency, BigDecimal revenue, BigDecimal invoiceTotal,
            BigDecimal paidInvoices, BigDecimal unpaidInvoices, BigDecimal receivables,
            BigDecimal payables, BigDecimal overdueInvoices, long invoiceCount) { }
}
