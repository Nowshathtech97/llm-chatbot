
package com.nowshath.llm.chatbot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ChatRequest {

    private String conversationId;

    @NotBlank(message = "Message cannot be empty")
    @Size(max = 10000, message = "Message cannot exceed 10000 characters")
    private String message;

    public ChatRequest() {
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
}
