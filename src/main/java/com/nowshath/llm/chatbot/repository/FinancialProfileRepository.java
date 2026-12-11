
package com.nowshath.llm.chatbot.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import com.nowshath.llm.chatbot.entity.AccountType;
import com.nowshath.llm.chatbot.entity.FinancialProfile;

@Repository
public class FinancialProfileRepository {

    private final JdbcTemplate jdbcTemplate;

    public FinancialProfileRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<FinancialProfile> rowMapper =
            new RowMapper<FinancialProfile>() {

        @Override
        public FinancialProfile mapRow(ResultSet rs, int rowNum)
                throws SQLException {

            FinancialProfile profile = new FinancialProfile();

            profile.setProfileId(rs.getString("profile_id"));
            profile.setUserId(rs.getString("user_id"));
            profile.setAccountType(
                    AccountType.valueOf(rs.getString("account_type"))
            );
            profile.setDefaultCurrency(
                    rs.getString("default_currency")
            );
            profile.setMonthlySavingsTarget(
                    rs.getBigDecimal("monthly_savings_target")
            );
            profile.setMonthlyExpenseBudget(
                    rs.getBigDecimal("monthly_expense_budget")
            );
            profile.setEmergencyFundTarget(
                    rs.getBigDecimal("emergency_fund_target")
            );
            profile.setCreatedAt(
                    rs.getObject("created_at",
                            java.time.OffsetDateTime.class)
            );
            profile.setUpdatedAt(
                    rs.getObject("updated_at",
                            java.time.OffsetDateTime.class)
            );

            return profile;
        }
    };

    // Fetch the single profile owned by a user.
    public Optional<FinancialProfile> findByUserId(String userId) {

        String sql = """
                SELECT *
                FROM financial_profiles
                WHERE user_id = ?
                """;

        return jdbcTemplate.query(sql, rowMapper, userId)
                .stream()
                .findFirst();
    }

    // Insert a new profile and return it with its persisted timestamps.
    public FinancialProfile save(FinancialProfile profile) {

        String sql = """
                INSERT INTO financial_profiles (
                    profile_id,
                    user_id,
                    account_type,
                    default_currency,
                    monthly_savings_target,
                    monthly_expense_budget,
                    emergency_fund_target
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                profile.getProfileId(),
                profile.getUserId(),
                profile.getAccountType().name(),
                profile.getDefaultCurrency(),
                profile.getMonthlySavingsTarget(),
                profile.getMonthlyExpenseBudget(),
                profile.getEmergencyFundTarget()
        );

        return findByUserId(profile.getUserId())
                .orElseThrow();
    }

    // Update an existing profile, scoped to its owner.
    public void update(FinancialProfile profile) {

        String sql = """
                UPDATE financial_profiles
                SET account_type = ?,
                    default_currency = ?,
                    monthly_savings_target = ?,
                    monthly_expense_budget = ?,
                    emergency_fund_target = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE user_id = ?
                """;

        jdbcTemplate.update(
                sql,
                profile.getAccountType().name(),
                profile.getDefaultCurrency(),
                profile.getMonthlySavingsTarget(),
                profile.getMonthlyExpenseBudget(),
                profile.getEmergencyFundTarget(),
                profile.getUserId()
        );
    }
}
