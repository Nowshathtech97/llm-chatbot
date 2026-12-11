package com.nowshath.llm.chatbot.repository;

import java.sql.Date;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import com.nowshath.llm.chatbot.entity.FinancialReminder;
import com.nowshath.llm.chatbot.entity.ReminderCategory;
import com.nowshath.llm.chatbot.entity.ReminderStatus;

/**
 * Data access for in-app financial reminders. Every statement is scoped to the
 * owning user and uses bound parameters, so a user can never read or change
 * another user's reminders and SQL injection is not possible.
 *
 * <p>Reminders are de-duplicated by the (user_id, unique_key) unique constraint:
 * {@code insertIfAbsent} relies on ON CONFLICT DO NOTHING so re-running the
 * generator never creates a duplicate for the same reference.
 */
@Repository
public class FinancialReminderRepository {

    private final JdbcTemplate jdbcTemplate;

    public FinancialReminderRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<FinancialReminder> reminderMapper = (rs, rowNum) -> {
        FinancialReminder reminder = new FinancialReminder();
        reminder.setReminderId(rs.getString("reminder_id"));
        reminder.setUserId(rs.getString("user_id"));
        reminder.setCategory(
                ReminderCategory.valueOf(rs.getString("category")));
        reminder.setReminderType(rs.getString("reminder_type"));
        reminder.setTitle(rs.getString("title"));
        reminder.setDescription(rs.getString("description"));
        reminder.setReferenceType(rs.getString("reference_type"));
        reminder.setReferenceId(rs.getString("reference_id"));
        reminder.setDueDate(rs.getObject("due_date", LocalDate.class));
        reminder.setAmount(rs.getBigDecimal("amount"));
        reminder.setCurrency(rs.getString("currency"));
        reminder.setStatus(ReminderStatus.valueOf(rs.getString("status")));
        reminder.setUniqueKey(rs.getString("unique_key"));
        reminder.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        reminder.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        return reminder;
    };

    // Insert a reminder unless one already exists for this user and unique key.
    // Returns the number of rows inserted (0 when it was a duplicate).
    public int insertIfAbsent(FinancialReminder reminder) {

        String sql = """
                INSERT INTO financial_reminders (
                    reminder_id, user_id, category, reminder_type, title,
                    description, reference_type, reference_id, due_date, amount,
                    currency, status, unique_key
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (user_id, unique_key) DO NOTHING
                """;

        return jdbcTemplate.update(
                sql,
                reminder.getReminderId(),
                reminder.getUserId(),
                reminder.getCategory().name(),
                reminder.getReminderType(),
                reminder.getTitle(),
                reminder.getDescription(),
                reminder.getReferenceType(),
                reminder.getReferenceId(),
                reminder.getDueDate() == null
                        ? null
                        : Date.valueOf(reminder.getDueDate()),
                reminder.getAmount(),
                reminder.getCurrency(),
                reminder.getStatus().name(),
                reminder.getUniqueKey()
        );
    }

    public List<FinancialReminder> findByUser(String userId) {
        return jdbcTemplate.query(
                """
                SELECT * FROM financial_reminders
                WHERE user_id = ?
                ORDER BY due_date ASC NULLS LAST, created_at DESC
                """,
                reminderMapper,
                userId
        );
    }

    public List<FinancialReminder> findByUserAndStatus(
            String userId,
            ReminderStatus status) {

        return jdbcTemplate.query(
                """
                SELECT * FROM financial_reminders
                WHERE user_id = ? AND status = ?
                ORDER BY due_date ASC NULLS LAST, created_at DESC
                """,
                reminderMapper,
                userId,
                status.name()
        );
    }

    public Optional<FinancialReminder> findByIdAndUser(
            String reminderId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT * FROM financial_reminders
                WHERE reminder_id = ? AND user_id = ?
                """,
                reminderMapper,
                reminderId,
                userId
        ).stream().findFirst();
    }

    public int updateStatus(
            String reminderId,
            String userId,
            ReminderStatus status) {

        return jdbcTemplate.update(
                """
                UPDATE financial_reminders
                SET status = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE reminder_id = ? AND user_id = ?
                """,
                status.name(),
                reminderId,
                userId
        );
    }

    public int deleteByIdAndUser(String reminderId, String userId) {
        return jdbcTemplate.update(
                """
                DELETE FROM financial_reminders
                WHERE reminder_id = ? AND user_id = ?
                """,
                reminderId,
                userId
        );
    }
}
