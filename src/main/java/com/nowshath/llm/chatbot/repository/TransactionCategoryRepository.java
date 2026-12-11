
package com.nowshath.llm.chatbot.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import com.nowshath.llm.chatbot.entity.AccountType;
import com.nowshath.llm.chatbot.entity.TransactionCategory;
import com.nowshath.llm.chatbot.entity.TransactionType;

/**
 * Data access for the income / expense category catalogue. System categories
 * ({@code user_id IS NULL}) are shared; custom categories belong to one user.
 */
@Repository
public class TransactionCategoryRepository {

    private final JdbcTemplate jdbcTemplate;

    public TransactionCategoryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<TransactionCategory> rowMapper =
            new RowMapper<TransactionCategory>() {

        @Override
        public TransactionCategory mapRow(ResultSet rs, int rowNum)
                throws SQLException {

            TransactionCategory category = new TransactionCategory();

            category.setCategoryId(rs.getString("category_id"));
            category.setUserId(rs.getString("user_id"));
            category.setAccountType(
                    AccountType.valueOf(rs.getString("account_type"))
            );
            category.setCategoryName(rs.getString("category_name"));
            category.setTransactionType(
                    TransactionType.valueOf(rs.getString("transaction_type"))
            );
            category.setCreatedAt(
                    rs.getObject("created_at", java.time.OffsetDateTime.class)
            );

            return category;
        }
    };

    public Optional<TransactionCategory> findById(String categoryId) {

        String sql = """
                SELECT *
                FROM transaction_categories
                WHERE category_id = ?
                """;

        return jdbcTemplate.query(sql, rowMapper, categoryId)
                .stream()
                .findFirst();
    }

    // A category is accessible to a user if it is system-defined or owned by
    // that user. Used to validate the category on a transaction.
    public Optional<TransactionCategory> findAccessible(
            String categoryId,
            String userId) {

        String sql = """
                SELECT *
                FROM transaction_categories
                WHERE category_id = ?
                AND (user_id IS NULL OR user_id = ?)
                """;

        return jdbcTemplate.query(sql, rowMapper, categoryId, userId)
                .stream()
                .findFirst();
    }

    // System categories plus the user's custom categories for an account type,
    // optionally narrowed to one transaction type. System rows are listed first.
    public List<TransactionCategory> findAvailable(
            String userId,
            AccountType accountType,
            TransactionType transactionType) {

        List<Object> params = new ArrayList<>();

        StringBuilder sql = new StringBuilder("""
                SELECT *
                FROM transaction_categories
                WHERE account_type = ?
                AND (user_id IS NULL OR user_id = ?)
                """);

        params.add(accountType.name());
        params.add(userId);

        if (transactionType != null) {
            sql.append(" AND transaction_type = ?");
            params.add(transactionType.name());
        }

        sql.append(" ORDER BY (user_id IS NOT NULL), LOWER(category_name)");

        return jdbcTemplate.query(sql.toString(), rowMapper, params.toArray());
    }

    // True when the user (or the shared system catalogue) already has a category
    // with the same account type, transaction type and name.
    public boolean existsForUserOrSystem(
            String userId,
            AccountType accountType,
            TransactionType transactionType,
            String categoryName) {

        String sql = """
                SELECT COUNT(*)
                FROM transaction_categories
                WHERE account_type = ?
                AND transaction_type = ?
                AND LOWER(category_name) = LOWER(?)
                AND (user_id IS NULL OR user_id = ?)
                """;

        Integer count = jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                accountType.name(),
                transactionType.name(),
                categoryName,
                userId
        );

        return count != null && count > 0;
    }

    public TransactionCategory insert(TransactionCategory category) {

        String sql = """
                INSERT INTO transaction_categories (
                    category_id,
                    user_id,
                    account_type,
                    category_name,
                    transaction_type
                )
                VALUES (?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                category.getCategoryId(),
                category.getUserId(),
                category.getAccountType().name(),
                category.getCategoryName(),
                category.getTransactionType().name()
        );

        return findById(category.getCategoryId()).orElseThrow();
    }
}
