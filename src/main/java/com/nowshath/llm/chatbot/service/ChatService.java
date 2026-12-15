
package com.nowshath.llm.chatbot.service;

import com.nowshath.llm.chatbot.ai.AiProvider;
import com.nowshath.llm.chatbot.ai.FinancialContextService;
import com.nowshath.llm.chatbot.dto.ChatResponse;
import com.nowshath.llm.chatbot.repository.ConversationRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class ChatService {

    private static final Logger logger =
            LoggerFactory.getLogger(ChatService.class);

    private final AiProvider aiProvider;
    private final ConversationRepository conversationRepository;
    private final FinancialContextService financialContextService;

    public ChatService(
            @Qualifier("geminiAiProvider") AiProvider aiProvider,
            ConversationRepository conversationRepository,
            FinancialContextService financialContextService) {

        this.aiProvider = aiProvider;
        this.conversationRepository = conversationRepository;
        this.financialContextService = financialContextService;
    }

    public ChatResponse chat(
            String conversationId,
            String message,
            String userId) {

        long requestStart = System.nanoTime();

        logger.info("Chat request received for authenticated user");

        boolean isNewConversation =
                conversationId == null || conversationId.isBlank();

        if (isNewConversation) {
            conversationId = UUID.randomUUID().toString();

            logger.info(
                    "New conversation created with ID: {}",
                    conversationId
            );
        }

        String currentTitle =
                conversationRepository.getConversationTitleOrNull(
                        conversationId,
                        userId
                );

        if (!isNewConversation && currentTitle == null) {
            logger.warn("Conversation not found or not owned by user");

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Conversation not found"
            );
        }

        // Measure financial context preparation
        long contextStart = System.nanoTime();

        String financialContext =
                financialContextService.buildContext(userId);

        long contextDuration =
                (System.nanoTime() - contextStart) / 1_000_000;

        logger.info(
                "CHAT_PERFORMANCE financial_context_ms={}",
                contextDuration
        );

        // Measure AI provider execution
        long aiStart = System.nanoTime();

        String response = aiProvider.generateResponse(
                conversationId,
                message,
                financialContext
        );

        long aiDuration =
                (System.nanoTime() - aiStart) / 1_000_000;

        logger.info(
                "CHAT_PERFORMANCE ai_provider_ms={}",
                aiDuration
        );

        logger.info("AI response generated successfully");

        if (isNewConversation) {
            conversationRepository.createConversation(
                    conversationId,
                    message,
                    userId
            );
        } else if ("New Conversation".equals(currentTitle)) {
            conversationRepository.updateConversationTitle(
                    conversationId,
                    message,
                    userId
            );
        }

        conversationRepository.updateConversationTimestamp(
                conversationId,
                userId
        );

        logger.info("Conversation updated successfully");

        long totalDuration =
                (System.nanoTime() - requestStart) / 1_000_000;

        logger.info(
                "CHAT_PERFORMANCE total_request_ms={}",
                totalDuration
        );

        return new ChatResponse(
                conversationId,
                message,
                response
        );
    }
}
