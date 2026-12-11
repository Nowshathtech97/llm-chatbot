package com.nowshath.llm.chatbot.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.memory.repository.jdbc.JdbcChatMemoryRepository;
import org.springframework.stereotype.Component;

@Component
public class GeminiAiProvider implements AiProvider {

    private static final String PERSONA =
            "You are CashFlow AI, a helpful personal-finance assistant. "
            + "Answer ONLY using the user's real financial data provided below. "
            + "Never invent or estimate numbers; if the data needed is absent, "
            + "say you do not have it. Never combine different currencies. "
            + "Do not give regulated financial advice; provide general guidance.";

    private static final String DATA_HEADER =
            "\n\n=== USER FINANCIAL DATA ===\n";

    private final ChatClient chatClient;

    public GeminiAiProvider(
            ChatClient.Builder chatClientBuilder,
            JdbcChatMemoryRepository chatMemoryRepository) {

        ChatMemory chatMemory = MessageWindowChatMemory.builder()
                .chatMemoryRepository(chatMemoryRepository)
                .maxMessages(20)
                .build();

        this.chatClient = chatClientBuilder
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

        String system = (financialContext == null || financialContext.isBlank())
                ? PERSONA
                : PERSONA + DATA_HEADER + financialContext;

        return chatClient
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
    }
}
