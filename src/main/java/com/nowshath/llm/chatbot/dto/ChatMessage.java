package com.nowshath.llm.chatbot.dto;

public class ChatMessage {

    private String conversationId;
    private String userMessage;
    private String aiResponse;

    public ChatMessage() {
    }

    public ChatMessage(String conversationId, String userMessage, String aiResponse) {
        this.conversationId = conversationId;
        this.userMessage = userMessage;
        this.aiResponse = aiResponse;
    }

    public String getConversationId() {
        return conversationId;
    }

    public void setConversationId(String conversationId) {
        this.conversationId = conversationId;
    }

    public String getUserMessage() {
        return userMessage;
    }

    public void setUserMessage(String userMessage) {
        this.userMessage = userMessage;
    }

    public String getAiResponse() {
        return aiResponse;
    }

    public void setAiResponse(String aiResponse) {
        this.aiResponse = aiResponse;
    }
}