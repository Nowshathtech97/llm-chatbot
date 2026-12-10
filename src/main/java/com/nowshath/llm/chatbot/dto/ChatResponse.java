package com.nowshath.llm.chatbot.dto;

public class ChatResponse {

    private String conversationId;
    private String message;
    private String response;

    public ChatResponse() {
    }

    public ChatResponse(String conversationId, String message, String response) {
        this.conversationId = conversationId;
        this.message = message;
        this.response = response;
    }

    public String getConversationId() {
        return conversationId;
    }

    public void setConversationId(String conversationId) {
        this.conversationId = conversationId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getResponse() {
        return response;
    }

    public void setResponse(String response) {
        this.response = response;
    }
}