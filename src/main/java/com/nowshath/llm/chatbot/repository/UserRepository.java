
package com.nowshath.llm.chatbot.repository;

import java.util.Optional;

import com.nowshath.llm.chatbot.entity.User;

public interface UserRepository {

    // Save a new user
    User save(User user);

    // Find user using email
    Optional<User> findByEmail(String email);

    // Check whether email already exists
    boolean existsByEmail(String email);

    // Find user using user ID
    Optional<User> findByUserId(String userId);
}
