
package com.nowshath.llm.chatbot.repository;

import java.sql.Date;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import com.nowshath.llm.chatbot.entity.AssetType;
import com.nowshath.llm.chatbot.entity.Investment;
import com.nowshath.llm.chatbot.entity.InvestmentTransaction;
import com.nowshath.llm.chatbot.entity.InvestmentTransactionType;
import com.nowshath.llm.chatbot.entity.InvestmentValuation;

/**
 * Data access for the investment module. Every statement is scoped to the owning
 * user and uses bound parameters, so a user can never read or change another
 * user's holdings and SQL injection is not possible.
 */
@Repository
public class InvestmentRepository {

    private final JdbcTemplate jdbcTemplate;

    public InvestmentRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Investment> investmentMapper = (rs, rowNum) -> {
        Investment investment = new Investment();
        investment.setInvestmentId(rs.getString("investment_id"));
        investment.setUserId(rs.getString("user_id"));
        investment.setName(rs.getString("name"));
        investment.setAssetType(AssetType.valueOf(rs.getString("asset_type")));
        investment.setPlatform(rs.getString("platform"));
        investment.setSymbol(rs.getString("symbol"));
        investment.setCurrency(rs.getString("currency"));
        investment.setQuantity(rs.getBigDecimal("quantity"));
        investment.setAvgCost(rs.getBigDecimal("avg_cost"));
        investment.setInvestedAmount(rs.getBigDecimal("invested_amount"));
        investment.setRealizedPnl(rs.getBigDecimal("realized_pnl"));
        investment.setCurrentPrice(rs.getBigDecimal("current_price"));
        investment.setCurrentValue(rs.getBigDecimal("current_value"));
        investment.setValuationDate(
                rs.getObject("valuation_date", OffsetDateTime.class));
        investment.setValuationSource(rs.getString("valuation_source"));
        investment.setNotes(rs.getString("notes"));
        investment.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        investment.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        return investment;
    };

    private final RowMapper<InvestmentTransaction> transactionMapper =
            (rs, rowNum) -> {
        InvestmentTransaction transaction = new InvestmentTransaction();
        transaction.setInvestmentTransactionId(
                rs.getString("investment_transaction_id"));
        transaction.setInvestmentId(rs.getString("investment_id"));
        transaction.setUserId(rs.getString("user_id"));
        transaction.setTransactionType(InvestmentTransactionType.valueOf(
                rs.getString("transaction_type")));
        transaction.setQuantity(rs.getBigDecimal("quantity"));
        transaction.setPrice(rs.getBigDecimal("price"));
        transaction.setAmount(rs.getBigDecimal("amount"));
        transaction.setFees(rs.getBigDecimal("fees"));
        transaction.setCurrency(rs.getString("currency"));
        transaction.setRealizedPnl(rs.getBigDecimal("realized_pnl"));
        transaction.setTransactionDate(
                rs.getObject("transaction_date", LocalDate.class));
        transaction.setNotes(rs.getString("notes"));
        transaction.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        return transaction;
    };

    private final RowMapper<InvestmentValuation> valuationMapper = (rs, rowNum) -> {
        InvestmentValuation valuation = new InvestmentValuation();
        valuation.setValuationId(rs.getString("valuation_id"));
        valuation.setInvestmentId(rs.getString("investment_id"));
        valuation.setUserId(rs.getString("user_id"));
        valuation.setPrice(rs.getBigDecimal("price"));
        valuation.setValue(rs.getBigDecimal("value"));
        valuation.setValuationDate(
                rs.getObject("valuation_date", OffsetDateTime.class));
        valuation.setSource(rs.getString("source"));
        valuation.setNotes(rs.getString("notes"));
        valuation.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        return valuation;
    };

    // ==========================================
    // INVESTMENTS
    // ==========================================

    public Investment insertInvestment(Investment investment) {
        String sql = """
                INSERT INTO investments (
                    investment_id, user_id, name, asset_type, platform, symbol,
                    currency, quantity, avg_cost, invested_amount, realized_pnl,
                    current_price, current_value, valuation_date,
                    valuation_source, notes
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                investment.getInvestmentId(),
                investment.getUserId(),
                investment.getName(),
                investment.getAssetType().name(),
                investment.getPlatform(),
                investment.getSymbol(),
                investment.getCurrency(),
                investment.getQuantity(),
                investment.getAvgCost(),
                investment.getInvestedAmount(),
                investment.getRealizedPnl(),
                investment.getCurrentPrice(),
                investment.getCurrentValue(),
                investment.getValuationDate(),
                investment.getValuationSource(),
                investment.getNotes()
        );

        return findInvestmentByIdAndUser(
                investment.getInvestmentId(),
                investment.getUserId()
        ).orElseThrow();
    }

    public int updateInvestment(Investment investment) {
        String sql = """
                UPDATE investments
                SET name = ?,
                    asset_type = ?,
                    platform = ?,
                    symbol = ?,
                    currency = ?,
                    quantity = ?,
                    avg_cost = ?,
                    invested_amount = ?,
                    realized_pnl = ?,
                    current_price = ?,
                    current_value = ?,
                    valuation_date = ?,
                    valuation_source = ?,
                    notes = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE investment_id = ?
                AND user_id = ?
                """;

        return jdbcTemplate.update(
                sql,
                investment.getName(),
                investment.getAssetType().name(),
                investment.getPlatform(),
                investment.getSymbol(),
                investment.getCurrency(),
                investment.getQuantity(),
                investment.getAvgCost(),
                investment.getInvestedAmount(),
                investment.getRealizedPnl(),
                investment.getCurrentPrice(),
                investment.getCurrentValue(),
                investment.getValuationDate(),
                investment.getValuationSource(),
                investment.getNotes(),
                investment.getInvestmentId(),
                investment.getUserId()
        );
    }

    public Optional<Investment> findInvestmentByIdAndUser(
            String investmentId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT * FROM investments
                WHERE investment_id = ? AND user_id = ?
                """,
                investmentMapper,
                investmentId,
                userId
        ).stream().findFirst();
    }

    public List<Investment> findInvestmentsByUser(String userId) {
        return jdbcTemplate.query(
                """
                SELECT * FROM investments
                WHERE user_id = ?
                ORDER BY asset_type ASC, LOWER(name) ASC, created_at ASC
                """,
                investmentMapper,
                userId
        );
    }

    public int deleteInvestmentByIdAndUser(String investmentId, String userId) {
        return jdbcTemplate.update(
                "DELETE FROM investments WHERE investment_id = ? AND user_id = ?",
                investmentId,
                userId
        );
    }

    // ==========================================
    // TRANSACTIONS
    // ==========================================

    public InvestmentTransaction insertTransaction(
            InvestmentTransaction transaction) {

        String sql = """
                INSERT INTO investment_transactions (
                    investment_transaction_id, investment_id, user_id,
                    transaction_type, quantity, price, amount, fees, currency,
                    realized_pnl, transaction_date, notes
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                transaction.getInvestmentTransactionId(),
                transaction.getInvestmentId(),
                transaction.getUserId(),
                transaction.getTransactionType().name(),
                transaction.getQuantity(),
                transaction.getPrice(),
                transaction.getAmount(),
                transaction.getFees(),
                transaction.getCurrency(),
                transaction.getRealizedPnl(),
                Date.valueOf(transaction.getTransactionDate()),
                transaction.getNotes()
        );

        return findTransactionByIdAndUser(
                transaction.getInvestmentTransactionId(),
                transaction.getUserId()
        ).orElseThrow();
    }

    public Optional<InvestmentTransaction> findTransactionByIdAndUser(
            String investmentTransactionId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT * FROM investment_transactions
                WHERE investment_transaction_id = ? AND user_id = ?
                """,
                transactionMapper,
                investmentTransactionId,
                userId
        ).stream().findFirst();
    }

    public List<InvestmentTransaction> findTransactionsByInvestment(
            String investmentId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT * FROM investment_transactions
                WHERE investment_id = ? AND user_id = ?
                ORDER BY transaction_date DESC, created_at DESC
                """,
                transactionMapper,
                investmentId,
                userId
        );
    }

    public int deleteTransactionByIdAndUser(
            String investmentTransactionId,
            String userId) {

        return jdbcTemplate.update(
                """
                DELETE FROM investment_transactions
                WHERE investment_transaction_id = ? AND user_id = ?
                """,
                investmentTransactionId,
                userId
        );
    }

    /** Persist the realized result derived by the chronological position replay. */
    public int updateTransactionRealizedPnl(
            String investmentTransactionId, String investmentId,
            String userId, java.math.BigDecimal realizedPnl) {
        return jdbcTemplate.update("""
                UPDATE investment_transactions
                SET realized_pnl = ?
                WHERE investment_transaction_id = ?
                  AND investment_id = ? AND user_id = ?
                """, realizedPnl, investmentTransactionId, investmentId, userId);
    }

    // ==========================================
    // VALUATIONS
    // ==========================================

    public InvestmentValuation insertValuation(
            InvestmentValuation valuation) {

        String sql = """
                INSERT INTO investment_valuations (
                    valuation_id, investment_id, user_id, price, value,
                    valuation_date, source, notes
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                valuation.getValuationId(),
                valuation.getInvestmentId(),
                valuation.getUserId(),
                valuation.getPrice(),
                valuation.getValue(),
                valuation.getValuationDate(),
                valuation.getSource(),
                valuation.getNotes()
        );

        return findValuationByIdAndUser(
                valuation.getValuationId(),
                valuation.getUserId()
        ).orElseThrow();
    }

    public Optional<InvestmentValuation> findValuationByIdAndUser(
            String valuationId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT * FROM investment_valuations
                WHERE valuation_id = ? AND user_id = ?
                """,
                valuationMapper,
                valuationId,
                userId
        ).stream().findFirst();
    }

    public List<InvestmentValuation> findValuationsByInvestment(
            String investmentId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT * FROM investment_valuations
                WHERE investment_id = ? AND user_id = ?
                ORDER BY valuation_date DESC, created_at DESC
                """,
                valuationMapper,
                investmentId,
                userId
        );
    }

    public int deleteValuationByIdAndUser(String valuationId, String userId) {
        return jdbcTemplate.update(
                """
                DELETE FROM investment_valuations
                WHERE valuation_id = ? AND user_id = ?
                """,
                valuationId,
                userId
        );
    }
}
