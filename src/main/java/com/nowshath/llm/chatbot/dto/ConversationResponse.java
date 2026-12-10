
package com.nowshath.llm.chatbot.dto;

import java.util.List;

public class ConversationResponse {

    private String conversationId;
    private List<ConversationMessage> messages;

    public ConversationResponse() {
    }

    public ConversationResponse(
            String conversationId,
            List<ConversationMessage> messages) {

        this.conversationId = conversationId;
        this.messages = messages;
    }

    public String getConversationId() {
        return conversationId;
    }

    public void setConversationId(String conversationId) {
        this.conversationId = conversationId;
    }

    public List<ConversationMessage> getMessages() {
        return messages;
    }

    public void setMessages(List<ConversationMessage> messages) {
        this.messages = messages;
    }
}
