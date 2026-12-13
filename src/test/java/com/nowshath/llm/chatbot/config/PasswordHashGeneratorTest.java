
package com.nowshath.llm.chatbot.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Verifies that {@link PasswordHashGenerator} keeps the application's BCrypt
 * behaviour and produces verifiable hashes, without any hardcoded plaintext.
 */
class PasswordHashGeneratorTest {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Test
    void hashProducesVerifiableBcryptHash() {
        String hash = PasswordHashGenerator.hash("example-pass-123");

        assertTrue(hash.startsWith("$2"), "expected a BCrypt hash prefix");
        assertTrue(encoder.matches("example-pass-123", hash),
                "the produced hash must verify against its input");
    }

    @Test
    void hashIsNotReusableForAnotherPassword() {
        String hash = PasswordHashGenerator.hash("example-pass-123");

        assertFalse(encoder.matches("a-different-password", hash));
    }

    @Test
    void eachCallUsesAFreshSalt() {
        // BCrypt salts randomly, so the same input never yields the same hash twice.
        assertNotEquals(PasswordHashGenerator.hash("same-input"), PasswordHashGenerator.hash("same-input"));
    }
}
