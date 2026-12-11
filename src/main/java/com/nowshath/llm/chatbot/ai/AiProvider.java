package com.nowshath.llm.chatbot.ai;

public interface AiProvider {

    String generateResponse(
            String conversationId,
            String message,
            String financialContext
    );
}
