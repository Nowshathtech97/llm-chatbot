
package com.nowshath.llm.chatbot.repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import com.nowshath.llm.chatbot.dto.CurrencyTotal;
import com.nowshath.llm.chatbot.entity.PaymentMethod;
import com.nowshath.llm.chatbot.entity.Transaction;
import com.nowshath.llm.chatbot.entity.TransactionType;

/**
 * Data access for income / expense transactions. Every statement is scoped to
 * the owning user and uses bound parameters (no string concatenation of user
 * input) so a user can never touch another user's records and SQL injection is
 * not possible.
 */
@Repository
public class TransactionRepository {

    private final JdbcTemplate jdbcTemplate;

    public TransactionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Transaction> rowMapper =
            new RowMapper<Transaction>() {

        @Override
        public Transaction mapRow(ResultSet rs, int rowNum)
                throws SQLException {

            Transaction transaction = new Transaction();

            transaction.setTransactionId(rs.getString("transaction_id"));
            transaction.setUserId(rs.getString("user_id"));
            transaction.setTransactionType(
                    TransactionType.valueOf(rs.getString("transaction_type"))
            );
            transaction.setAmount(rs.getBigDecimal("amount"));
            transaction.setCurrency(rs.getString("currency"));
            transaction.setCategoryId(rs.getString("category_id"));
            transaction.setCategory(rs.getString("category"));
            transaction.setDescription(rs.getString("description"));
            transaction.setPaymentMethod(
                    PaymentMethod.valueOf(rs.getString("payment_method"))
            );
            transaction.setTransactionDate(
                    rs.getObject("transaction_date", java.time.LocalDate.class)
            );
            transaction.setNotes(rs.getString("notes"));
            transaction.setCreatedAt(
                    rs.getObject("created_at", java.time.OffsetDateTime.class)
            );
            transaction.setUpdatedAt(
                    rs.getObject("updated_at", java.time.OffsetDateTime.class)
            );

            return transaction;
        }
    };

    // Insert a new transaction and return it with its persisted timestamps.
    public Transaction insert(Transaction transaction) {

        String sql = """
                INSERT INTO transactions (
                    transaction_id,
                    user_id,
                    transaction_type,
                    amount,
                    currency,
                    category_id,
                    category,
                    description,
                    payment_method,
                    transaction_date,
                    notes
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                transaction.getTransactionId(),
                transaction.getUserId(),
                transaction.getTransactionType().name(),
                transaction.getAmount(),
                transaction.getCurrency(),
                transaction.getCategoryId(),
                transaction.getCategory(),
                transaction.getDescription(),
                transaction.getPaymentMethod().name(),
                Date.valueOf(transaction.getTransactionDate()),
                transaction.getNotes()
        );

        return findByIdAndUser(
                transaction.getTransactionId(),
                transaction.getUserId()
        ).orElseThrow();
    }

    // Fetch a single transaction only when it belongs to the user.
    public Optional<Transaction> findByIdAndUser(
            String transactionId,
            String userId) {

        String sql = """
                SELECT *
                FROM transactions
                WHERE transaction_id = ?
                AND user_id = ?
                """;

        return jdbcTemplate.query(sql, rowMapper, transactionId, userId)
                .stream()
                .findFirst();
    }

    // Update a transaction only when it belongs to the user. Returns the number
    // of rows affected so the caller can distinguish "not found" from success.
    public int update(Transaction transaction) {

        String sql = """
                UPDATE transactions
                SET transaction_type = ?,
                    amount = ?,
                    currency = ?,
                    category_id = ?,
                    category = ?,
                    description = ?,
                    payment_method = ?,
                    transaction_date = ?,
                    notes = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE transaction_id = ?
                AND user_id = ?
                """;

        return jdbcTemplate.update(
                sql,
                transaction.getTransactionType().name(),
                transaction.getAmount(),
                transaction.getCurrency(),
                transaction.getCategoryId(),
                transaction.getCategory(),
                transaction.getDescription(),
                transaction.getPaymentMethod().name(),
                Date.valueOf(transaction.getTransactionDate()),
                transaction.getNotes(),
                transaction.getTransactionId(),
                transaction.getUserId()
        );
    }

    // Delete a transaction only when it belongs to the user.
    public int deleteByIdAndUser(String transactionId, String userId) {

        String sql = """
                DELETE FROM transactions
                WHERE transaction_id = ?
                AND user_id = ?
                """;

        return jdbcTemplate.update(sql, transactionId, userId);
    }

    // Page of transactions for the user, newest/amount sorted per orderBy.
    public List<Transaction> find(
            String userId,
            TransactionFilter filter,
            String orderBy,
            int limit,
            int offset) {

        List<Object> params = new ArrayList<>();

        String where = buildWhere(userId, filter, params);

        String sql = "SELECT * FROM transactions"
                + where
                + " ORDER BY " + orderBy
                + " LIMIT ? OFFSET ?";

        params.add(limit);
        params.add(offset);

        return jdbcTemplate.query(sql, rowMapper, params.toArray());
    }

    // Total number of rows matching the user's filters.
    public long count(String userId, TransactionFilter filter) {

        List<Object> params = new ArrayList<>();

        String where = buildWhere(userId, filter, params);

        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM transactions" + where,
                Long.class,
                params.toArray()
        );

        return total == null ? 0L : total;
    }

    // Income / expense totals per currency over the full filtered set. Currencies
    // are never summed together because that would need real exchange rates.
    public List<CurrencyTotal> summarize(
            String userId,
            TransactionFilter filter) {

        List<Object> params = new ArrayList<>();

        String where = buildWhere(userId, filter, params);

        String sql = """
                SELECT currency,
                       COALESCE(SUM(CASE WHEN transaction_type = 'INCOME'
                                         THEN amount ELSE 0 END), 0) AS total_income,
                       COALESCE(SUM(CASE WHEN transaction_type = 'EXPENSE'
                                         THEN amount ELSE 0 END), 0) AS total_expense,
                       COUNT(*) AS transaction_count
                FROM transactions
                """ + where + " GROUP BY currency ORDER BY currency";

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> {
                    BigDecimal income = rs.getBigDecimal("total_income");
                    BigDecimal expense = rs.getBigDecimal("total_expense");

                    if (income == null) {
                        income = BigDecimal.ZERO;
                    }
                    if (expense == null) {
                        expense = BigDecimal.ZERO;
                    }

                    return new CurrencyTotal(
                            rs.getString("currency"),
                            income,
                            expense,
                            income.subtract(expense),
                            rs.getLong("transaction_count")
                    );
                },
                params.toArray()
        );
    }

    // Income / expense totals grouped by calendar month, for one currency and
    // one date range. Months with no transactions are absent from the result;
    // the caller fills those gaps with zeroes so the chart series is unbroken.
    public List<MonthlyAggregate> findMonthlyTotals(
            String userId,
            String currency,
            LocalDate startDate,
            LocalDate endDate) {

        String sql = """
                SELECT to_char(date_trunc('month', transaction_date), 'YYYY-MM') AS month,
                       COALESCE(SUM(CASE WHEN transaction_type = 'INCOME'
                                         THEN amount ELSE 0 END), 0) AS total_income,
                       COALESCE(SUM(CASE WHEN transaction_type = 'EXPENSE'
                                         THEN amount ELSE 0 END), 0) AS total_expense
                FROM transactions
                WHERE user_id = ?
                AND currency = ?
                AND transaction_date >= ?
                AND transaction_date <= ?
                GROUP BY 1
                ORDER BY 1
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new MonthlyAggregate(
                        rs.getString("month"),
                        rs.getBigDecimal("total_income"),
                        rs.getBigDecimal("total_expense")
                ),
                userId,
                currency,
                Date.valueOf(startDate),
                Date.valueOf(endDate)
        );
    }

    // Totals grouped by category name for one transaction type, currency and
    // date range, largest first — this drives the category breakdown chart.
    public List<CategoryAggregate> findCategoryTotals(
            String userId,
            String currency,
            TransactionType transactionType,
            LocalDate startDate,
            LocalDate endDate) {

        String sql = """
                SELECT category,
                       SUM(amount) AS total_amount,
                       COUNT(*) AS transaction_count
                FROM transactions
                WHERE user_id = ?
                AND currency = ?
                AND transaction_type = ?
                AND transaction_date >= ?
                AND transaction_date <= ?
                GROUP BY category
                ORDER BY total_amount DESC, category ASC
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new CategoryAggregate(
                        rs.getString("category"),
                        rs.getBigDecimal("total_amount"),
                        rs.getLong("transaction_count")
                ),
                userId,
                currency,
                transactionType.name(),
                Date.valueOf(startDate),
                Date.valueOf(endDate)
        );
    }

    // Build the shared, parameterised WHERE clause for every query above.
    private String buildWhere(
            String userId,
            TransactionFilter filter,
            List<Object> params) {

        StringBuilder where = new StringBuilder(" WHERE user_id = ?");
        params.add(userId);

        if (filter == null) {
            return where.toString();
        }

        if (filter.getTransactionType() != null) {
            where.append(" AND transaction_type = ?");
            params.add(filter.getTransactionType().name());
        }

        if (filter.getCategoryId() != null
                && !filter.getCategoryId().isBlank()) {

            where.append(" AND category_id = ?");
            params.add(filter.getCategoryId().trim());

        } else if (filter.getCategory() != null
                && !filter.getCategory().isBlank()) {

            where.append(" AND LOWER(category) = LOWER(?)");
            params.add(filter.getCategory().trim());
        }

        if (filter.getCurrency() != null
                && !filter.getCurrency().isBlank()) {

            where.append(" AND currency = ?");
            params.add(filter.getCurrency().trim().toUpperCase());
        }

        if (filter.getPaymentMethod() != null) {
            where.append(" AND payment_method = ?");
            params.add(filter.getPaymentMethod().name());
        }

        if (filter.getStartDate() != null) {
            where.append(" AND transaction_date >= ?");
            params.add(Date.valueOf(filter.getStartDate()));
        }

        if (filter.getEndDate() != null) {
            where.append(" AND transaction_date <= ?");
            params.add(Date.valueOf(filter.getEndDate()));
        }

        if (filter.getSearch() != null && !filter.getSearch().isBlank()) {
            where.append(" AND description ILIKE ?");
            params.add("%" + filter.getSearch().trim() + "%");
        }

        return where.toString();
    }
}
