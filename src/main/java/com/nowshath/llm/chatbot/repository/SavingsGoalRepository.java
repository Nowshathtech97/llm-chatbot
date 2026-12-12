package com.nowshath.llm.chatbot.repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.nowshath.llm.chatbot.dto.SavingsGoalRequest;

@Repository
public class SavingsGoalRepository {
    static final String HISTORY_ENTRIES_SQL = """
            SELECT t.transaction_id, t.transaction_date, t.transaction_type, t.amount,
                   EXISTS (
                       SELECT 1
                       FROM credit_card_transactions cc
                       WHERE cc.ledger_transaction_id = t.transaction_id
                         AND cc.user_id = t.user_id
                         AND cc.currency = t.currency
                         AND cc.transaction_type = 'REFUND'
                         AND cc.amount = ABS(t.amount)
                   ) AS verified_refund
            FROM transactions t
            WHERE t.user_id = ? AND t.currency = ?
              AND t.transaction_date BETWEEN ? AND ?
            """;

    private final JdbcTemplate jdbc;
    public SavingsGoalRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public record Goal(String id, String name, BigDecimal target, BigDecimal saved,
                       String currency, java.time.LocalDate targetDate) { }

    /** Raw per-user, per-currency ledger snapshot for the requested period. */
    public record HistorySnapshot(BigDecimal netCapacity, int transactionCount,
            int distinctDates, int distinctWeeks, LocalDate firstDate, LocalDate lastDate) { }

    record LedgerEntry(String transactionId, LocalDate transactionDate,
            String transactionType, BigDecimal amount, boolean verifiedRefund) { }

    private Goal map(java.sql.ResultSet rs, int row) throws java.sql.SQLException {
        return new Goal(rs.getString("goal_id"), rs.getString("name"),
                rs.getBigDecimal("target_amount"), rs.getBigDecimal("saved_amount"),
                rs.getString("currency"), rs.getObject("target_date", java.time.LocalDate.class));
    }

    public List<Goal> list(String userId, String currency) {
        return jdbc.query("SELECT * FROM savings_goals WHERE user_id = ? AND currency = ? ORDER BY target_date, created_at",
                this::map, userId, currency);
    }
    public Optional<Goal> find(String userId, String id) {
        return jdbc.query("SELECT * FROM savings_goals WHERE user_id = ? AND goal_id = ?",
                this::map, userId, id).stream().findFirst();
    }
    public void insert(String id, String userId, SavingsGoalRequest r, BigDecimal target, BigDecimal saved, String currency) {
        jdbc.update("INSERT INTO savings_goals (goal_id,user_id,name,target_amount,saved_amount,currency,target_date) VALUES (?,?,?,?,?,?,?)",
                id, userId, r.getName().trim(), target, saved, currency, Date.valueOf(r.getTargetDate()));
    }
    public int update(String userId, String id, SavingsGoalRequest r, BigDecimal target, BigDecimal saved, String currency) {
        return jdbc.update("UPDATE savings_goals SET name=?, target_amount=?, saved_amount=?, currency=?, target_date=?, updated_at=CURRENT_TIMESTAMP WHERE user_id=? AND goal_id=?",
                r.getName().trim(), target, saved, currency, Date.valueOf(r.getTargetDate()), userId, id);
    }
    public int delete(String userId, String id) {
        return jdbc.update("DELETE FROM savings_goals WHERE user_id=? AND goal_id=?", userId, id);
    }
    public HistorySnapshot historySnapshot(String userId, String currency, LocalDate windowStart, LocalDate to) {
        List<LedgerEntry> entries = jdbc.query(HISTORY_ENTRIES_SQL,
                SavingsGoalRepository::mapLedgerEntry,
                userId, currency, Date.valueOf(windowStart), Date.valueOf(to));
        return aggregateHistory(entries);
    }

    private static LedgerEntry mapLedgerEntry(ResultSet rs, int row) throws SQLException {
        return new LedgerEntry(rs.getString("transaction_id"),
                rs.getObject("transaction_date", LocalDate.class),
                rs.getString("transaction_type"), rs.getBigDecimal("amount"),
                rs.getBoolean("verified_refund"));
    }

    static HistorySnapshot aggregateHistory(List<LedgerEntry> entries) {
        // The database primary key is the sole record identity. This preserves
        // separate rows with identical business fields and collapses a repeated
        // copy of the same row if a future query introduces a multiplying join.
        Map<String, LedgerEntry> byTransactionId = new LinkedHashMap<>();
        for (LedgerEntry entry : entries) {
            byTransactionId.putIfAbsent(entry.transactionId(), entry);
        }
        List<LedgerEntry> uniqueEntries = List.copyOf(byTransactionId.values());
        BigDecimal net = BigDecimal.ZERO;
        Set<LocalDate> dates = new HashSet<>();
        Set<LocalDate> weeks = new HashSet<>();
        LocalDate first = null;
        LocalDate last = null;
        int eligibleCount = 0;
        for (LedgerEntry entry : uniqueEntries) {
            if (!isEligible(entry)) continue;
            eligibleCount++;
            LocalDate date = entry.transactionDate();
            dates.add(date);
            weeks.add(date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)));
            first = first == null || date.isBefore(first) ? date : first;
            last = last == null || date.isAfter(last) ? date : last;
            // Signed negative expenses offset spending only when the typed
            // credit-card REFUND row verifies the ledger relationship.
            if ("INCOME".equals(entry.transactionType())) net = net.add(entry.amount());
            else if ("EXPENSE".equals(entry.transactionType())) net = net.subtract(entry.amount());
        }
        return new HistorySnapshot(net.max(BigDecimal.ZERO), eligibleCount, dates.size(),
                weeks.size(), first, last);
    }

    private static boolean isEligible(LedgerEntry entry) {
        if ("INCOME".equals(entry.transactionType())) return entry.amount().signum() > 0;
        if (!"EXPENSE".equals(entry.transactionType())) return false;
        return entry.amount().signum() > 0 || (entry.amount().signum() < 0 && entry.verifiedRefund());
    }
}
