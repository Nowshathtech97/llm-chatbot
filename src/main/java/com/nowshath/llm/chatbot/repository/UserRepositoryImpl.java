
package com.nowshath.llm.chatbot.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import com.nowshath.llm.chatbot.entity.User;

@Repository
public class UserRepositoryImpl implements UserRepository {

    private final JdbcTemplate jdbcTemplate;

    public UserRepositoryImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<User> userRowMapper = new RowMapper<User>() {
        @Override
        public User mapRow(ResultSet rs, int rowNum)
                throws SQLException {

            User user = new User();

            user.setUserId(rs.getString("user_id"));
            user.setFullName(rs.getString("full_name"));
            user.setEmail(rs.getString("email"));
            user.setPassword(rs.getString("password"));
            user.setCreatedAt(
                rs.getObject("created_at",
                    java.time.OffsetDateTime.class)
            );

            return user;
        }
    };

    @Override
    public User save(User user) {

        String sql = """
            INSERT INTO users (
                user_id,
                full_name,
                email,
                password
            )
            VALUES (?, ?, ?, ?)
            """;

        jdbcTemplate.update(
            sql,
            user.getUserId(),
            user.getFullName(),
            user.getEmail(),
            user.getPassword()
        );

        return findByUserId(user.getUserId())
                .orElseThrow();
    }

    @Override
    public Optional<User> findByEmail(String email) {

        String sql = """
            SELECT *
            FROM users
            WHERE LOWER(email) = LOWER(?)
            """;

        return jdbcTemplate.query(
            sql,
            userRowMapper,
            email
        ).stream().findFirst();
    }

    @Override
    public boolean existsByEmail(String email) {

        String sql = """
            SELECT EXISTS (
                SELECT 1
                FROM users
                WHERE LOWER(email) = LOWER(?)
            )
            """;

        Boolean exists = jdbcTemplate.queryForObject(
            sql,
            Boolean.class,
            email
        );

        return Boolean.TRUE.equals(exists);
    }

    @Override
    public Optional<User> findByUserId(String userId) {

        String sql = """
            SELECT *
            FROM users
            WHERE user_id = ?
            """;

        return jdbcTemplate.query(
            sql,
            userRowMapper,
            userId
        ).stream().findFirst();
    }
}
