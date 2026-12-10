
package com.nowshath.llm.chatbot.dto;

import java.time.OffsetDateTime;

public class UserResponse {

    private String userId;
    private String fullName;
    private String email;
    private OffsetDateTime createdAt;

    public UserResponse() {
    }

    public UserResponse(String userId, String fullName,
                        String email, OffsetDateTime createdAt) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.createdAt = createdAt;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
