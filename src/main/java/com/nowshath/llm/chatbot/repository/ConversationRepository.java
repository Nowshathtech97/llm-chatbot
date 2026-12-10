
package com.nowshath.llm.chatbot.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class ConversationRepository {

    private final JdbcTemplate jdbcTemplate;

    public ConversationRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Create a conversation for a specific user
    public void createConversation(
            String conversationId,
            String title,
            String userId) {

        String sql = """
                INSERT INTO conversations
                (conversation_id, title, user_id)
                VALUES (?, ?, ?)
                """;

        jdbcTemplate.update(sql, conversationId, title, userId);
    }

    // Update timestamp only if the conversation belongs to the user
    public void updateConversationTimestamp(
            String conversationId,
            String userId) {

        String sql = """
                UPDATE conversations
                SET updated_at = CURRENT_TIMESTAMP
                WHERE conversation_id = ?
                AND user_id = ?
                """;

        jdbcTemplate.update(sql, conversationId, userId);
    }

    // Update title only if the conversation belongs to the user
    public void updateConversationTitle(
            String conversationId,
            String title,
            String userId) {

        String sql = """
                UPDATE conversations
                SET title = ?
                WHERE conversation_id = ?
                AND user_id = ?
                """;

        jdbcTemplate.update(sql, title, conversationId, userId);
    }

    // Get conversation title for a specific user
    public String getConversationTitle(
            String conversationId,
            String userId) {

        String sql = """
                SELECT title
                FROM conversations
                WHERE conversation_id = ?
                AND user_id = ?
                """;

        return jdbcTemplate.queryForObject(
                sql,
                String.class,
                conversationId,
                userId
        );
    }

    // Get conversation title or null if not owned by the user
    public String getConversationTitleOrNull(
            String conversationId,
            String userId) {

        String sql = """
                SELECT title
                FROM conversations
                WHERE conversation_id = ?
                AND user_id = ?
                """;

        List<String> titles = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> rs.getString("title"),
                conversationId,
                userId
        );

        return titles.isEmpty() ? null : titles.get(0);
    }

    // Delete only the user's conversation
    public void deleteConversation(
            String conversationId,
            String userId) {

        String sql = """
                DELETE FROM conversations
                WHERE conversation_id = ?
                AND user_id = ?
                """;

        jdbcTemplate.update(sql, conversationId, userId);
    }

    // Get all conversations belonging to a user
    public List<Map<String, Object>> getAllConversations(String userId) {

        String sql = """
                SELECT conversation_id, title, created_at, updated_at
                FROM conversations
                WHERE user_id = ?
                ORDER BY updated_at DESC
                """;

        return jdbcTemplate.queryForList(sql, userId);
    }

    // Get paginated conversations belonging to a user
    public List<Map<String, Object>> getAllConversations(
            String userId,
            int limit,
            int offset,
            String sort) {

        String orderBy = getSortOrder(sort);

        String sql = """
                SELECT conversation_id, title, created_at, updated_at
                FROM conversations
                WHERE user_id = ?
                ORDER BY
                """ + orderBy + " LIMIT ? OFFSET ?";

        return jdbcTemplate.queryForList(
                sql,
                userId,
                limit,
                offset
        );
    }

    // Count conversations belonging to a user
    public int countAllConversations(String userId) {

        String sql = """
                SELECT COUNT(*)
                FROM conversations
                WHERE user_id = ?
                """;

        return jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                userId
        );
    }

    // Search conversations belonging to a user
    public List<Map<String, Object>> searchConversations(
            String userId,
            String search,
            int limit,
            int offset,
            String sort) {

        String orderBy = getSortOrder(sort);

        String sql = """
                SELECT conversation_id, title, created_at, updated_at
                FROM conversations
                WHERE user_id = ?
                AND title ILIKE ?
                ORDER BY
                """ + orderBy + " LIMIT ? OFFSET ?";

        return jdbcTemplate.queryForList(
                sql,
                userId,
                "%" + search + "%",
                limit,
                offset
        );
    }

    // Count search results belonging to a user
    public int countSearchConversations(
            String userId,
            String search) {

        String sql = """
                SELECT COUNT(*)
                FROM conversations
                WHERE user_id = ?
                AND title ILIKE ?
                """;

        return jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                userId,
                "%" + search + "%"
        );
    }

    // Allow only supported sorting options
    private String getSortOrder(String sort) {

        return switch (sort == null ? "newest" : sort) {
            case "oldest" -> "updated_at ASC";
            case "alphabetical" -> "LOWER(title) ASC";
            default -> "updated_at DESC";
        };
    }
}
