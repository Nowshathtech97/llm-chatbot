
package com.nowshath.llm.chatbot.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.memory.repository.jdbc.JdbcChatMemoryRepository;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

@Component
public class GeminiAiProvider implements AiProvider {

    private static final Logger log =
            LoggerFactory.getLogger(GeminiAiProvider.class);

    private final ChatClient chatClient;

    public GeminiAiProvider(
            @Qualifier("googleGenAiChatModel") ChatModel geminiChatModel,
            JdbcChatMemoryRepository chatMemoryRepository) {

        if (geminiChatModel instanceof GoogleGenAiChatModel googleModel) {
            log.info(
                    "GEMINI_RUNTIME_CONFIG: model={}, thinkingLevel={}",
                    googleModel.getOptions().getModel(),
                    googleModel.getOptions().getThinkingLevel()
            );
        } else {
            log.warn(
                    "GEMINI_RUNTIME_CONFIG: Unexpected model class={}",
                    geminiChatModel.getClass().getName()
            );
        }

        ChatMemory chatMemory = MessageWindowChatMemory.builder()
                .chatMemoryRepository(chatMemoryRepository)
                .maxMessages(20)
                .build();

        this.chatClient = ChatClient.builder(geminiChatModel)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build()
                )
                .build();
    }

    @Override
    public String generateResponse(
            String conversationId,
            String message,
            String financialContext) {

        String system = CashFlowAiPersona.systemPrompt(financialContext);

        String response = chatClient
                .prompt()
                .system(system)
                .user(message)
                .advisors(advisor -> advisor
                        .param(
                                ChatMemory.CONVERSATION_ID,
                                conversationId
                        )
                )
                .call()
                .content();

        return responseOrFallback(response);
    }

    static String systemPrompt(String financialContext) {
        return CashFlowAiPersona.systemPrompt(financialContext);
    }

    static String responseOrFallback(String response) {
        return response == null || response.isBlank()
                ? "I couldn't generate a reliable answer from the available financial data. Please try again."
                : response;
    }
}
