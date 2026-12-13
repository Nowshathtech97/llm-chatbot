package com.nowshath.llm.chatbot.repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.nowshath.llm.chatbot.dto.FinancialModuleReports;
import com.nowshath.llm.chatbot.dto.FinancialModuleReports.CardReport;
import com.nowshath.llm.chatbot.dto.FinancialModuleReports.LoanReport;
import com.nowshath.llm.chatbot.dto.FinancialModuleReports.InvestmentReport;
import com.nowshath.llm.chatbot.dto.FinancialModuleReports.BusinessReport;

/** Read-only reporting queries over structured Phase 5 records. */
@Repository
public class FinancialModuleReportRepository {
    private final JdbcTemplate jdbc;
    public FinancialModuleReportRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public FinancialModuleReports report(String user, String currency, LocalDate start, LocalDate end) {
        List<CardReport> cards = jdbc.query("""
            SELECT c.card_id,c.card_name,c.currency,c.credit_limit,
              COALESCE(SUM(CASE WHEN t.transaction_type IN ('PURCHASE','FEE','INTEREST') AND t.transaction_date BETWEEN ? AND ? THEN t.amount ELSE 0 END),0) spend,
              COALESCE(SUM(CASE WHEN t.transaction_type='REFUND' AND t.transaction_date BETWEEN ? AND ? THEN t.amount ELSE 0 END),0) refunds,
              COALESCE(SUM(CASE WHEN t.transaction_type IN ('FEE','INTEREST') AND t.transaction_date BETWEEN ? AND ? THEN t.amount ELSE 0 END),0) fees,
              COALESCE(SUM(CASE WHEN t.transaction_type IN ('PURCHASE','FEE','INTEREST') THEN t.amount WHEN t.transaction_type IN ('REFUND','ADJUSTMENT') THEN -t.amount ELSE 0 END),0)
                - COALESCE((SELECT SUM(p2.amount) FROM credit_card_payments p2 WHERE p2.card_id=c.card_id AND p2.user_id=c.user_id AND p2.currency=c.currency),0) balance,
              COALESCE((SELECT SUM(p.amount) FROM credit_card_payments p WHERE p.card_id=c.card_id AND p.user_id=c.user_id AND p.currency=c.currency AND p.payment_date BETWEEN ? AND ?),0) payments
            FROM credit_cards c LEFT JOIN credit_card_transactions t ON t.card_id=c.card_id AND t.user_id=c.user_id AND t.currency=c.currency
            WHERE c.user_id=? AND c.currency=? GROUP BY c.card_id,c.card_name,c.currency,c.credit_limit
            """, (rs,n)-> { BigDecimal lim=rs.getBigDecimal("credit_limit"), bal=rs.getBigDecimal("balance"); return new CardReport(rs.getString("card_id"),rs.getString("card_name"),rs.getString("currency"),rs.getBigDecimal("spend"),rs.getBigDecimal("refunds"),rs.getBigDecimal("payments"),rs.getBigDecimal("fees"),bal,lim,lim.signum()==0?BigDecimal.ZERO:bal.multiply(new BigDecimal("100")).divide(lim,2,java.math.RoundingMode.HALF_UP)); }, Date.valueOf(start),Date.valueOf(end),Date.valueOf(start),Date.valueOf(end),Date.valueOf(start),Date.valueOf(end),Date.valueOf(start),Date.valueOf(end),user,currency);
        List<LoanReport> loans = jdbc.query("""
            SELECT l.loan_id,l.loan_name,l.currency,l.outstanding_principal,
              COALESCE(SUM(CASE WHEN p.payment_date BETWEEN ? AND ? THEN p.amount ELSE 0 END),0) paid,
              COALESCE(SUM(CASE WHEN p.payment_date BETWEEN ? AND ? THEN p.principal_component ELSE 0 END),0) principal,
              COALESCE(SUM(CASE WHEN p.payment_date BETWEEN ? AND ? THEN p.interest_component ELSE 0 END),0) interest,
              (SELECT COUNT(*) FROM loan_installments i WHERE i.loan_id=l.loan_id AND i.user_id=l.user_id AND i.status <> 'PAID') remaining
            FROM loans l LEFT JOIN loan_payments p ON p.loan_id=l.loan_id AND p.user_id=l.user_id AND p.currency=l.currency
            WHERE l.user_id=? AND l.currency=? GROUP BY l.loan_id,l.loan_name,l.currency,l.outstanding_principal
            """, (rs,n)->new LoanReport(rs.getString("loan_id"),rs.getString("loan_name"),rs.getString("currency"),rs.getBigDecimal("outstanding_principal"),rs.getBigDecimal("paid"),rs.getBigDecimal("principal"),rs.getBigDecimal("interest"),rs.getInt("remaining")), Date.valueOf(start),Date.valueOf(end),Date.valueOf(start),Date.valueOf(end),Date.valueOf(start),Date.valueOf(end),user,currency);
        List<InvestmentReport> investments = jdbc.query("""
            SELECT i.investment_id,i.name,i.currency,
              COALESCE(SUM(CASE WHEN t.transaction_type IN ('BUY','CONTRIBUTION') AND t.transaction_date BETWEEN ? AND ? THEN t.amount ELSE 0 END),0) contributions,
              i.current_value valuation,
              COALESCE(SUM(CASE WHEN t.transaction_type='SELL' AND t.transaction_date BETWEEN ? AND ? THEN t.realized_pnl ELSE 0 END),0) realized,
              CASE WHEN i.current_value IS NOT NULL THEN i.current_value-i.invested_amount ELSE NULL END unrealized
            FROM investments i LEFT JOIN investment_transactions t ON t.investment_id=i.investment_id AND t.user_id=i.user_id AND t.currency=i.currency
            WHERE i.user_id=? AND i.currency=? GROUP BY i.investment_id,i.name,i.currency,i.current_value,i.invested_amount
            """, (rs,n)->new InvestmentReport(rs.getString("investment_id"),rs.getString("name"),rs.getString("currency"),rs.getBigDecimal("contributions"),rs.getBigDecimal("valuation"),rs.getBigDecimal("realized"),rs.getBigDecimal("unrealized")), Date.valueOf(start),Date.valueOf(end),Date.valueOf(start),Date.valueOf(end),user,currency);
        BusinessReport business = jdbc.queryForObject("""
            SELECT COALESCE(SUM(CASE WHEN status NOT IN ('DRAFT','CANCELLED') AND invoice_date BETWEEN ? AND ? THEN total_amount ELSE 0 END),0) revenue,
              COALESCE(SUM(CASE WHEN status NOT IN ('DRAFT','CANCELLED') AND invoice_date BETWEEN ? AND ? THEN total_amount ELSE 0 END),0) invoice_total,
              COALESCE(SUM(CASE WHEN status='PAID' THEN total_amount ELSE 0 END),0) paid,
              COALESCE(SUM(CASE WHEN status IN ('ISSUED','PARTIALLY_PAID','OVERDUE') THEN total_amount ELSE 0 END),0) unpaid,
              COALESCE(SUM(CASE WHEN status NOT IN ('DRAFT','CANCELLED') THEN GREATEST(total_amount-amount_paid,0) ELSE 0 END),0) receivables,
              COALESCE((SELECT SUM(GREATEST(b.amount-b.amount_paid,0)) FROM business_bills b WHERE b.user_id=? AND b.currency=?),0) payables,
              COALESCE(SUM(CASE WHEN status='OVERDUE' OR (status IN ('ISSUED','PARTIALLY_PAID') AND due_date<CURRENT_DATE) THEN GREATEST(total_amount-amount_paid,0) ELSE 0 END),0) overdue,
              COUNT(*) FILTER (WHERE status NOT IN ('DRAFT','CANCELLED') AND invoice_date BETWEEN ? AND ?) invoice_count
            FROM business_invoices WHERE user_id=? AND currency=?
            """, (rs,n)->new BusinessReport(currency,rs.getBigDecimal("revenue"),rs.getBigDecimal("invoice_total"),rs.getBigDecimal("paid"),rs.getBigDecimal("unpaid"),rs.getBigDecimal("receivables"),rs.getBigDecimal("payables"),rs.getBigDecimal("overdue"),rs.getLong("invoice_count")),Date.valueOf(start),Date.valueOf(end),Date.valueOf(start),Date.valueOf(end),user,currency,Date.valueOf(start),Date.valueOf(end),user,currency);
        return new FinancialModuleReports(cards,loans,investments,business);
    }
}
