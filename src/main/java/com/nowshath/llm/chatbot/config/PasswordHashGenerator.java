
package com.nowshath.llm.chatbot.config;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PasswordHashGenerator {

    public static void main(String[] args) {

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        String password = "Dragon@2027";

        String hashedPassword = encoder.encode(password);

        System.out.println("BCrypt Hash: " + hashedPassword);
    }
}
