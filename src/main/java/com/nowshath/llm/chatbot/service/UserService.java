
package com.nowshath.llm.chatbot.service;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.dto.RegisterRequest;
import com.nowshath.llm.chatbot.dto.UserResponse;
import com.nowshath.llm.chatbot.entity.User;
import com.nowshath.llm.chatbot.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final FinancialProfileService financialProfileService;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            FinancialProfileService financialProfileService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.financialProfileService = financialProfileService;
    }

    public UserResponse register(RegisterRequest request) {

        String email = request.getEmail().trim().toLowerCase();
        String fullName = request.getFullName().trim();
        String rawPassword = request.getPassword();

        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password cannot exceed 72 UTF-8 bytes"
            );
        }

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email is already registered"
            );
        }

        User user = new User();

        user.setUserId(UUID.randomUUID().toString());
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setCreatedAt(OffsetDateTime.now());

        try {
            User savedUser = userRepository.save(user);

            // If the client supplied an account type at registration, create
            // the initial financial profile so onboarding does not repeat.
            if (savedUser != null && request.getAccountType() != null) {
                financialProfileService.createProfileIfAbsent(
                        savedUser.getUserId(),
                        request.getAccountType(),
                        null
                );
            }

            return new UserResponse(
                    savedUser.getUserId(),
                    savedUser.getFullName(),
                    savedUser.getEmail(),
                    savedUser.getCreatedAt()
            );

        } catch (DuplicateKeyException exception) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email is already registered"
            );
        }
    }
}
