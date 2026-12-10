package com.nowshath.llm.chatbot.ai;

import org.springframework.stereotype.Component;

@Component
public class MockAiProvider implements AiProvider {

    @Override
    public String generateResponse(
            String conversationId,
            String message) {

        return "Mock AI Response: You asked -> " + message
                + " | Conversation ID: " + conversationId;
    }
}