package com.nowshath.llm.chatbot.repository;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.nowshath.llm.chatbot.dto.ReminderPreferences;

@Repository
public class ReminderPreferencesRepository {
    private final JdbcTemplate jdbc;

    public ReminderPreferencesRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public ReminderPreferences find(String userId) {
        List<ReminderPreferences> rows = jdbc.query("""
                SELECT credit_cards, loans, business, savings_goals, investments, lead_time_days
                FROM reminder_preferences WHERE user_id = ?
                """, (rs, row) -> new ReminderPreferences(rs.getBoolean("credit_cards"),
                rs.getBoolean("loans"), rs.getBoolean("business"),
                rs.getBoolean("savings_goals"), rs.getBoolean("investments"),
                rs.getInt("lead_time_days")), userId);
        return rows.stream().findFirst().orElseGet(ReminderPreferences::defaults);
    }

    public void save(String userId, ReminderPreferences p) {
        jdbc.update("""
                INSERT INTO reminder_preferences (user_id, credit_cards, loans, business,
                    savings_goals, investments, lead_time_days, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                ON CONFLICT (user_id) DO UPDATE SET credit_cards=EXCLUDED.credit_cards,
                    loans=EXCLUDED.loans, business=EXCLUDED.business,
                    savings_goals=EXCLUDED.savings_goals, investments=EXCLUDED.investments,
                    lead_time_days=EXCLUDED.lead_time_days, updated_at=CURRENT_TIMESTAMP
                """, userId, p.creditCards(), p.loans(), p.business(), p.savingsGoals(),
                p.investments(), p.leadTimeDays());
    }
}
