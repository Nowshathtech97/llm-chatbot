package com.nowshath.llm.chatbot.dto;

public class ConversationMessage {

    private String role;
    private String message;
    private String timestamp;

    public ConversationMessage() {
    }

    public ConversationMessage(
            String role,
            String message,
            String timestamp) {

        this.role = role;
        this.message = message;
        this.timestamp = timestamp;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }
}