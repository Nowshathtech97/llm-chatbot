
package com.nowshath.llm.chatbot.repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import com.nowshath.llm.chatbot.entity.CardNetwork;
import com.nowshath.llm.chatbot.entity.CardStatus;
import com.nowshath.llm.chatbot.entity.CreditCard;
import com.nowshath.llm.chatbot.entity.CreditCardPayment;
import com.nowshath.llm.chatbot.entity.CreditCardStatement;
import com.nowshath.llm.chatbot.entity.CreditCardTransaction;
import com.nowshath.llm.chatbot.entity.CreditCardTransactionType;
import com.nowshath.llm.chatbot.entity.PaymentMethod;
import com.nowshath.llm.chatbot.entity.StatementStatus;

/**
 * Data access for the credit card module. Every statement is scoped to the
 * owning user and uses bound parameters, so a user can never read or change
 * another user's cards and SQL injection is impossible.
 *
 * Outstanding balance is derived, never stored: purchases, fees and interest
 * increase it; refunds and adjustments decrease it; bill payments (recorded in
 * credit_card_payments) settle it. A purchase is therefore counted exactly once
 * and paying the bill never creates a second expense.
 */
@Repository
public class CreditCardRepository {

    private final JdbcTemplate jdbcTemplate;

    public CreditCardRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** Purchases / refunds / fees / payments aggregated for one period. */
    public record ActivityTotals(
            BigDecimal purchases,
            BigDecimal refunds,
            BigDecimal fees,
            BigDecimal adjustments,
            BigDecimal payments) {
    }

    private final RowMapper<CreditCard> cardMapper = (rs, rowNum) -> {
        CreditCard card = new CreditCard();
        card.setCardId(rs.getString("card_id"));
        card.setUserId(rs.getString("user_id"));
        card.setCardName(rs.getString("card_name"));
        card.setBankName(rs.getString("bank_name"));
        card.setNickname(rs.getString("nickname"));
        card.setLast4(rs.getString("last4"));
        card.setNetwork(CardNetwork.valueOf(rs.getString("network")));
        card.setCreditLimit(rs.getBigDecimal("credit_limit"));
        card.setBillingDay(rs.getInt("billing_day"));
        card.setPaymentDueDay(rs.getInt("payment_due_day"));
        card.setMinDuePercent(rs.getBigDecimal("min_due_percent"));
        card.setCurrency(rs.getString("currency"));
        card.setStatus(CardStatus.valueOf(rs.getString("status")));
        card.setNotes(rs.getString("notes"));
        card.setCreatedAt(rs.getObject("created_at", java.time.OffsetDateTime.class));
        card.setUpdatedAt(rs.getObject("updated_at", java.time.OffsetDateTime.class));
        return card;
    };

    private final RowMapper<CreditCardTransaction> transactionMapper = (rs, rowNum) -> {
        CreditCardTransaction transaction = new CreditCardTransaction();
        transaction.setCcTransactionId(rs.getString("cc_transaction_id"));
        transaction.setCardId(rs.getString("card_id"));
        transaction.setUserId(rs.getString("user_id"));
        transaction.setTransactionType(
                CreditCardTransactionType.valueOf(rs.getString("transaction_type")));
        transaction.setDescription(rs.getString("description"));
        transaction.setAmount(rs.getBigDecimal("amount"));
        transaction.setCurrency(rs.getString("currency"));
        transaction.setCategory(rs.getString("category"));
        transaction.setTransactionDate(
                rs.getObject("transaction_date", LocalDate.class));
        transaction.setNotes(rs.getString("notes"));
        transaction.setStatementId(rs.getString("statement_id"));
        transaction.setLedgerTransactionId(rs.getString("ledger_transaction_id"));
        transaction.setCreatedAt(
                rs.getObject("created_at", java.time.OffsetDateTime.class));
        transaction.setUpdatedAt(
                rs.getObject("updated_at", java.time.OffsetDateTime.class));
        return transaction;
    };

    private final RowMapper<CreditCardStatement> statementMapper = (rs, rowNum) -> {
        CreditCardStatement statement = new CreditCardStatement();
        statement.setStatementId(rs.getString("statement_id"));
        statement.setCardId(rs.getString("card_id"));
        statement.setUserId(rs.getString("user_id"));
        statement.setPeriodStart(rs.getObject("period_start", LocalDate.class));
        statement.setPeriodEnd(rs.getObject("period_end", LocalDate.class));
        statement.setStatementDate(rs.getObject("statement_date", LocalDate.class));
        statement.setDueDate(rs.getObject("due_date", LocalDate.class));
        statement.setOpeningBalance(rs.getBigDecimal("opening_balance"));
        statement.setTotalPurchases(rs.getBigDecimal("total_purchases"));
        statement.setTotalRefunds(rs.getBigDecimal("total_refunds"));
        statement.setTotalFees(rs.getBigDecimal("total_fees"));
        statement.setTotalPayments(rs.getBigDecimal("total_payments"));
        statement.setClosingBalance(rs.getBigDecimal("closing_balance"));
        statement.setMinimumDue(rs.getBigDecimal("minimum_due"));
        statement.setAmountPaid(rs.getBigDecimal("amount_paid"));
        statement.setStatus(StatementStatus.valueOf(rs.getString("status")));
        statement.setCurrency(rs.getString("currency"));
        statement.setCreatedAt(
                rs.getObject("created_at", java.time.OffsetDateTime.class));
        statement.setUpdatedAt(
                rs.getObject("updated_at", java.time.OffsetDateTime.class));
        return statement;
    };

    private final RowMapper<CreditCardPayment> paymentMapper = (rs, rowNum) -> {
        CreditCardPayment payment = new CreditCardPayment();
        payment.setPaymentId(rs.getString("payment_id"));
        payment.setCardId(rs.getString("card_id"));
        payment.setStatementId(rs.getString("statement_id"));
        payment.setUserId(rs.getString("user_id"));
        payment.setAmount(rs.getBigDecimal("amount"));
        payment.setCurrency(rs.getString("currency"));
        payment.setPaymentDate(rs.getObject("payment_date", LocalDate.class));
        payment.setPaymentMethod(
                PaymentMethod.valueOf(rs.getString("payment_method")));
        payment.setReference(rs.getString("reference"));
        payment.setNotes(rs.getString("notes"));
        payment.setCreatedAt(
                rs.getObject("created_at", java.time.OffsetDateTime.class));
        return payment;
    };

    // ==========================================
    // CARDS
    // ==========================================

    public CreditCard insertCard(CreditCard card) {
        String sql = """
                INSERT INTO credit_cards (
                    card_id, user_id, card_name, bank_name, nickname, last4,
                    network, credit_limit, billing_day, payment_due_day,
                    min_due_percent, currency, status, notes
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                card.getCardId(),
                card.getUserId(),
                card.getCardName(),
                card.getBankName(),
                card.getNickname(),
                card.getLast4(),
                card.getNetwork().name(),
                card.getCreditLimit(),
                card.getBillingDay(),
                card.getPaymentDueDay(),
                card.getMinDuePercent(),
                card.getCurrency(),
                card.getStatus().name(),
                card.getNotes()
        );

        return findCardByIdAndUser(card.getCardId(), card.getUserId()).orElseThrow();
    }

    public int updateCard(CreditCard card) {
        String sql = """
                UPDATE credit_cards
                SET card_name = ?,
                    bank_name = ?,
                    nickname = ?,
                    last4 = ?,
                    network = ?,
                    credit_limit = ?,
                    billing_day = ?,
                    payment_due_day = ?,
                    min_due_percent = ?,
                    currency = ?,
                    status = ?,
                    notes = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE card_id = ?
                AND user_id = ?
                """;

        return jdbcTemplate.update(
                sql,
                card.getCardName(),
                card.getBankName(),
                card.getNickname(),
                card.getLast4(),
                card.getNetwork().name(),
                card.getCreditLimit(),
                card.getBillingDay(),
                card.getPaymentDueDay(),
                card.getMinDuePercent(),
                card.getCurrency(),
                card.getStatus().name(),
                card.getNotes(),
                card.getCardId(),
                card.getUserId()
        );
    }

    public Optional<CreditCard> findCardByIdAndUser(String cardId, String userId) {
        return jdbcTemplate.query(
                "SELECT * FROM credit_cards WHERE card_id = ? AND user_id = ?",
                cardMapper,
                cardId,
                userId
        ).stream().findFirst();
    }

    public List<CreditCard> findCardsByUser(String userId) {
        return jdbcTemplate.query(
                """
                SELECT * FROM credit_cards
                WHERE user_id = ?
                ORDER BY status ASC, LOWER(card_name) ASC, created_at ASC
                """,
                cardMapper,
                userId
        );
    }

    public int deleteCardByIdAndUser(String cardId, String userId) {
        return jdbcTemplate.update(
                "DELETE FROM credit_cards WHERE card_id = ? AND user_id = ?",
                cardId,
                userId
        );
    }

    // ==========================================
    // DERIVED BALANCES
    // ==========================================

    // Outstanding per card = card activity - bill payments. Cards with no
    // activity are absent from the map; the caller treats missing as zero.
    public Map<String, BigDecimal> outstandingByCard(String userId) {
        Map<String, BigDecimal> balances = new LinkedHashMap<>();

        jdbcTemplate.query(
                """
                SELECT t.card_id,
                       COALESCE(SUM(CASE
                           WHEN t.transaction_type IN ('PURCHASE', 'FEE', 'INTEREST')
                               THEN t.amount
                           WHEN t.transaction_type IN ('REFUND', 'ADJUSTMENT')
                               THEN -t.amount
                           ELSE 0 END), 0) AS activity
                FROM credit_card_transactions t
                JOIN credit_cards c ON c.card_id = t.card_id AND c.user_id = t.user_id
                WHERE t.user_id = ? AND t.currency = c.currency
                GROUP BY t.card_id
                """,
                rs -> {
                    balances.put(
                            rs.getString("card_id"),
                            rs.getBigDecimal("activity")
                    );
                },
                userId
        );

        jdbcTemplate.query(
                """
                SELECT p.card_id, COALESCE(SUM(p.amount), 0) AS paid
                FROM credit_card_payments p
                JOIN credit_cards c ON c.card_id = p.card_id AND c.user_id = p.user_id
                WHERE p.user_id = ? AND p.currency = c.currency
                GROUP BY p.card_id
                """,
                rs -> {
                    String cardId = rs.getString("card_id");
                    BigDecimal paid = rs.getBigDecimal("paid");
                    BigDecimal current = balances.getOrDefault(
                            cardId, BigDecimal.ZERO);
                    balances.put(cardId, current.subtract(paid));
                },
                userId
        );

        return balances;
    }

    public BigDecimal outstandingForCard(String cardId, String userId) {
        return outstandingByCard(userId)
                .getOrDefault(cardId, BigDecimal.ZERO);
    }

    // Remaining due on every open (not fully paid) statement, per card.
    public Map<String, BigDecimal> openStatementRemainingByCard(String userId) {
        Map<String, BigDecimal> remaining = new LinkedHashMap<>();

        jdbcTemplate.query(
                """
                SELECT s.card_id,
                       COALESCE(SUM(GREATEST(s.closing_balance - s.amount_paid, 0)), 0)
                           AS remaining
                FROM credit_card_statements s
                JOIN credit_cards c ON c.card_id = s.card_id AND c.user_id = s.user_id
                WHERE s.user_id = ? AND s.currency = c.currency
                AND s.status <> 'FULLY_PAID'
                GROUP BY s.card_id
                """,
                rs -> {
                    remaining.put(
                            rs.getString("card_id"),
                            rs.getBigDecimal("remaining")
                    );
                },
                userId
        );

        return remaining;
    }

    // Minimum amount still due across a card's open statements.
    public Map<String, BigDecimal> openStatementMinimumByCard(String userId) {
        Map<String, BigDecimal> minimum = new LinkedHashMap<>();

        jdbcTemplate.query(
                """
                SELECT s.card_id,
                       COALESCE(SUM(GREATEST(s.minimum_due - s.amount_paid, 0)), 0)
                           AS min_due
                FROM credit_card_statements s
                JOIN credit_cards c ON c.card_id = s.card_id AND c.user_id = s.user_id
                WHERE s.user_id = ? AND s.currency = c.currency
                AND s.status <> 'FULLY_PAID'
                GROUP BY s.card_id
                """,
                rs -> {
                    minimum.put(
                            rs.getString("card_id"),
                            rs.getBigDecimal("min_due")
                    );
                },
                userId
        );

        return minimum;
    }

    // ==========================================
    // CARD TRANSACTIONS
    // ==========================================

    public CreditCardTransaction insertTransaction(
            CreditCardTransaction transaction) {

        String sql = """
                INSERT INTO credit_card_transactions (
                    cc_transaction_id, card_id, user_id, transaction_type,
                    description, amount, currency, category, transaction_date,
                    notes, statement_id, ledger_transaction_id
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                transaction.getCcTransactionId(),
                transaction.getCardId(),
                transaction.getUserId(),
                transaction.getTransactionType().name(),
                transaction.getDescription(),
                transaction.getAmount(),
                transaction.getCurrency(),
                transaction.getCategory(),
                Date.valueOf(transaction.getTransactionDate()),
                transaction.getNotes(),
                transaction.getStatementId(),
                transaction.getLedgerTransactionId()
        );

        return findTransactionByIdAndUser(
                transaction.getCcTransactionId(),
                transaction.getUserId()
        ).orElseThrow();
    }

    public Optional<CreditCardTransaction> findTransactionByIdAndUser(
            String ccTransactionId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT * FROM credit_card_transactions
                WHERE cc_transaction_id = ? AND user_id = ?
                """,
                transactionMapper,
                ccTransactionId,
                userId
        ).stream().findFirst();
    }

    public List<CreditCardTransaction> findTransactionsByCard(
            String cardId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT t.* FROM credit_card_transactions t
                JOIN credit_cards c ON c.card_id = t.card_id AND c.user_id = t.user_id
                WHERE t.card_id = ? AND t.user_id = ? AND t.currency = c.currency
                ORDER BY t.transaction_date DESC, t.created_at DESC
                """,
                transactionMapper,
                cardId,
                userId
        );
    }

    public List<CreditCardTransaction> findRecentTransactionsByUser(
            String userId,
            int limit) {

        return jdbcTemplate.query(
                """
                SELECT t.* FROM credit_card_transactions t
                JOIN credit_cards c ON c.card_id = t.card_id AND c.user_id = t.user_id
                WHERE t.user_id = ? AND t.currency = c.currency
                ORDER BY t.transaction_date DESC, t.created_at DESC
                LIMIT ?
                """,
                transactionMapper,
                userId,
                limit
        );
    }

    public int deleteTransactionByIdAndUser(
            String ccTransactionId,
            String userId) {

        return jdbcTemplate.update(
                """
                DELETE FROM credit_card_transactions
                WHERE cc_transaction_id = ? AND user_id = ?
                """,
                ccTransactionId,
                userId
        );
    }

    public ActivityTotals activityTotals(
            String cardId,
            String userId,
            LocalDate start,
            LocalDate end) {

        return jdbcTemplate.queryForObject(
                """
                SELECT
                    COALESCE(SUM(CASE WHEN t.transaction_type = 'PURCHASE'
                        THEN t.amount ELSE 0 END), 0) AS purchases,
                    COALESCE(SUM(CASE WHEN t.transaction_type = 'REFUND'
                        THEN t.amount ELSE 0 END), 0) AS refunds,
                    COALESCE(SUM(CASE WHEN t.transaction_type IN ('FEE', 'INTEREST')
                        THEN t.amount ELSE 0 END), 0) AS fees,
                    COALESCE(SUM(CASE WHEN t.transaction_type = 'ADJUSTMENT'
                        THEN t.amount ELSE 0 END), 0) AS adjustments,
                    0 AS payments
                FROM credit_card_transactions t
                JOIN credit_cards c ON c.card_id = t.card_id AND c.user_id = t.user_id
                WHERE t.card_id = ? AND t.user_id = ? AND t.currency = c.currency
                AND t.transaction_date >= ? AND t.transaction_date <= ?
                """,
                (rs, rowNum) -> new ActivityTotals(
                        rs.getBigDecimal("purchases"),
                        rs.getBigDecimal("refunds"),
                        rs.getBigDecimal("fees"),
                        rs.getBigDecimal("adjustments"),
                        rs.getBigDecimal("payments")
                ),
                cardId,
                userId,
                Date.valueOf(start),
                Date.valueOf(end)
        );
    }

    // ==========================================
    // STATEMENTS
    // ==========================================

    public CreditCardStatement insertStatement(CreditCardStatement statement) {
        String sql = """
                INSERT INTO credit_card_statements (
                    statement_id, card_id, user_id, period_start, period_end,
                    statement_date, due_date, opening_balance, total_purchases,
                    total_refunds, total_fees, total_payments, closing_balance,
                    minimum_due, amount_paid, status, currency
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                statement.getStatementId(),
                statement.getCardId(),
                statement.getUserId(),
                Date.valueOf(statement.getPeriodStart()),
                Date.valueOf(statement.getPeriodEnd()),
                Date.valueOf(statement.getStatementDate()),
                Date.valueOf(statement.getDueDate()),
                statement.getOpeningBalance(),
                statement.getTotalPurchases(),
                statement.getTotalRefunds(),
                statement.getTotalFees(),
                statement.getTotalPayments(),
                statement.getClosingBalance(),
                statement.getMinimumDue(),
                statement.getAmountPaid(),
                statement.getStatus().name(),
                statement.getCurrency()
        );

        return findStatementByIdAndUser(
                statement.getStatementId(),
                statement.getUserId()
        ).orElseThrow();
    }

    public int updateStatement(CreditCardStatement statement) {
        String sql = """
                UPDATE credit_card_statements
                SET amount_paid = ?,
                    total_payments = ?,
                    status = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE statement_id = ?
                AND user_id = ?
                """;

        return jdbcTemplate.update(
                sql,
                statement.getAmountPaid(),
                statement.getTotalPayments(),
                statement.getStatus().name(),
                statement.getStatementId(),
                statement.getUserId()
        );
    }

    public Optional<CreditCardStatement> findStatementByIdAndUser(
            String statementId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT * FROM credit_card_statements
                WHERE statement_id = ? AND user_id = ?
                """,
                statementMapper,
                statementId,
                userId
        ).stream().findFirst();
    }

    public List<CreditCardStatement> findStatementsByCard(
            String cardId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT s.* FROM credit_card_statements s
                JOIN credit_cards c ON c.card_id = s.card_id AND c.user_id = s.user_id
                WHERE s.card_id = ? AND s.user_id = ? AND s.currency = c.currency
                ORDER BY s.statement_date DESC, s.created_at DESC
                """,
                statementMapper,
                cardId,
                userId
        );
    }

    // Statements that still have a balance, for the overview / reminders.
    public List<CreditCardStatement> findOpenStatementsByUser(String userId) {
        return jdbcTemplate.query(
                """
                SELECT s.* FROM credit_card_statements s
                JOIN credit_cards c ON c.card_id = s.card_id AND c.user_id = s.user_id
                WHERE s.user_id = ? AND s.currency = c.currency
                AND s.status <> 'FULLY_PAID'
                AND s.closing_balance - s.amount_paid > 0
                ORDER BY s.due_date ASC
                """,
                statementMapper,
                userId
        );
    }

    public int deleteStatementByIdAndUser(String statementId, String userId) {
        return jdbcTemplate.update(
                """
                DELETE FROM credit_card_statements
                WHERE statement_id = ? AND user_id = ?
                """,
                statementId,
                userId
        );
    }

    // ==========================================
    // PAYMENTS
    // ==========================================

    public CreditCardPayment insertPayment(CreditCardPayment payment) {
        String sql = """
                INSERT INTO credit_card_payments (
                    payment_id, card_id, statement_id, user_id, amount,
                    currency, payment_date, payment_method, reference, notes
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                payment.getPaymentId(),
                payment.getCardId(),
                payment.getStatementId(),
                payment.getUserId(),
                payment.getAmount(),
                payment.getCurrency(),
                Date.valueOf(payment.getPaymentDate()),
                payment.getPaymentMethod().name(),
                payment.getReference(),
                payment.getNotes()
        );

        return findPaymentByIdAndUser(
                payment.getPaymentId(),
                payment.getUserId()
        ).orElseThrow();
    }

    public Optional<CreditCardPayment> findPaymentByIdAndUser(
            String paymentId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT * FROM credit_card_payments
                WHERE payment_id = ? AND user_id = ?
                """,
                paymentMapper,
                paymentId,
                userId
        ).stream().findFirst();
    }

    public List<CreditCardPayment> findPaymentsByCard(
            String cardId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT p.* FROM credit_card_payments p
                JOIN credit_cards c ON c.card_id = p.card_id AND c.user_id = p.user_id
                WHERE p.card_id = ? AND p.user_id = ? AND p.currency = c.currency
                ORDER BY p.payment_date DESC, p.created_at DESC
                """,
                paymentMapper,
                cardId,
                userId
        );
    }

    public BigDecimal sumPaymentsByStatement(
            String statementId,
            String userId) {

        BigDecimal total = jdbcTemplate.queryForObject(
                """
                SELECT COALESCE(SUM(p.amount), 0)
                FROM credit_card_payments p
                JOIN credit_card_statements s ON s.statement_id = p.statement_id
                    AND s.user_id = p.user_id
                JOIN credit_cards c ON c.card_id = s.card_id AND c.user_id = s.user_id
                WHERE p.statement_id = ? AND p.user_id = ?
                  AND p.currency = s.currency AND s.currency = c.currency
                """,
                BigDecimal.class,
                statementId,
                userId
        );

        return total == null ? BigDecimal.ZERO : total;
    }

    // Payment totals per card within a period, used when generating statements.
    public BigDecimal sumPaymentsByCardInPeriod(
            String cardId,
            String userId,
            LocalDate start,
            LocalDate end) {

        BigDecimal total = jdbcTemplate.queryForObject(
                """
                SELECT COALESCE(SUM(p.amount), 0)
                FROM credit_card_payments p
                JOIN credit_cards c ON c.card_id = p.card_id AND c.user_id = p.user_id
                WHERE p.card_id = ? AND p.user_id = ? AND p.currency = c.currency
                AND p.payment_date >= ? AND p.payment_date <= ?
                """,
                BigDecimal.class,
                cardId,
                userId,
                Date.valueOf(start),
                Date.valueOf(end)
        );

        return total == null ? BigDecimal.ZERO : total;
    }

    public int deletePaymentByIdAndUser(String paymentId, String userId) {
        return jdbcTemplate.update(
                """
                DELETE FROM credit_card_payments
                WHERE payment_id = ? AND user_id = ?
                """,
                paymentId,
                userId
        );
    }
}
