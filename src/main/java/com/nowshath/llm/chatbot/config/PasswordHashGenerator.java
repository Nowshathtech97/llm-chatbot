
package com.nowshath.llm.chatbot.config;

import java.io.Console;
import java.util.Arrays;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Developer utility that prints a BCrypt hash for a password supplied at runtime.
 *
 * <p>The password is never hardcoded and never written to output. It is read from
 * the {@code PASSWORD_TO_HASH} environment variable, or from a masked interactive
 * prompt when a console is available. Only the resulting hash is printed, so the
 * value can be copied into configuration without exposing the plaintext.</p>
 *
 * <p>Usage (set the variable, then run):</p>
 * <pre>
 *   set PASSWORD_TO_HASH=&lt;your password&gt;
 *   java com.nowshath.llm.chatbot.config.PasswordHashGenerator
 * </pre>
 * <p>Or run it in an interactive terminal and type the password when prompted.</p>
 */
public final class PasswordHashGenerator {

    /** Environment variable that may hold the password to hash. */
    static final String ENV_VAR = "PASSWORD_TO_HASH";

    private PasswordHashGenerator() {
    }

    /**
     * Hashes the supplied password using the same BCrypt encoder the application uses.
     */
    public static String hash(String password) {
        return new BCryptPasswordEncoder().encode(password);
    }

    public static void main(String[] args) {
        char[] password = resolvePassword();
        if (password == null || password.length == 0) {
            System.err.println("No password supplied. Set the " + ENV_VAR
                    + " environment variable, or run in an interactive terminal to be prompted.");
            return;
        }
        try {
            // Only the hash is printed; the plaintext is never written to output.
            System.out.println("BCrypt Hash: " + hash(new String(password)));
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private static char[] resolvePassword() {
        String fromEnv = System.getenv(ENV_VAR);
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv.toCharArray();
        }
        Console console = System.console();
        if (console != null) {
            return console.readPassword("Enter password to hash (input hidden): ");
        }
        return null;
    }
}
