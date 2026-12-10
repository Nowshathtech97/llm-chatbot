
package com.nowshath.llm.chatbot.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.dto.LoginRequest;
import com.nowshath.llm.chatbot.dto.LoginResponse;
import com.nowshath.llm.chatbot.entity.User;
import com.nowshath.llm.chatbot.repository.UserRepository;
import com.nowshath.llm.chatbot.security.JwtService;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private LoginRequest request;
    private User user;

    @BeforeEach
    void setUp() {

        request = new LoginRequest();
        request.setEmail("test@example.com");
        request.setPassword("Test@123");

        user = new User();
        user.setUserId("test-user-id");
        user.setFullName("Test User");
        user.setEmail("test@example.com");
        user.setPassword("encoded-password");
        user.setCreatedAt(OffsetDateTime.now());
    }

    @Test
    void loginSuccessfully() {

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches("Test@123", "encoded-password"))
                .thenReturn(true);

        when(jwtService.generateToken("test-user-id", "test@example.com"))
                .thenReturn("mock-jwt-token");

        LoginResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("mock-jwt-token", response.getAccessToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals("test-user-id", response.getUserId());
        assertEquals("Test User", response.getFullName());
        assertEquals("test@example.com", response.getEmail());
    }

    @Test
    void loginWithInvalidEmailShouldFail() {

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(request)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
    }

    @Test
    void loginWithWrongPasswordShouldFail() {

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches("Test@123", "encoded-password"))
                .thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(request)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
    }
}
