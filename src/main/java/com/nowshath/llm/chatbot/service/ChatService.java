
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

        logger.info("Chat request received for authenticated user");

        // Step 1: Check whether conversation ID was provided
        boolean isNewConversation =
                conversationId == null || conversationId.isBlank();

        // Step 2: Generate ID for a new conversation
        if (isNewConversation) {

            conversationId = UUID.randomUUID().toString();

            logger.info(
                    "New conversation created with ID: {}",
                    conversationId
            );

        }

        // Step 3: Verify conversation ownership
        String currentTitle =
                conversationRepository.getConversationTitleOrNull(
                        conversationId,
                        userId
                );

        // Step 4: Reject missing or unowned existing conversations
        if (!isNewConversation && currentTitle == null) {

            logger.warn("Conversation not found or not owned by user");

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Conversation not found"
            );
        }

        // Step 5: Generate AI response
        logger.info("Generating AI response");

        String financialContext =
                financialContextService.buildContext(userId);

        String response = aiProvider.generateResponse(
                conversationId,
                message,
                financialContext
        );

        logger.info("AI response generated successfully");

        // Step 6: Save new conversation with its owner
        if (isNewConversation) {

            conversationRepository.createConversation(
                    conversationId,
                    message,
                    userId
            );

        }

        // Step 7: Update title if it is still the default title
        else if ("New Conversation".equals(currentTitle)) {

            conversationRepository.updateConversationTitle(
                    conversationId,
                    message,
                    userId
            );

        }

        // Step 8: Update timestamp for the authenticated user
        conversationRepository.updateConversationTimestamp(
                conversationId,
                userId
        );

        logger.info("Conversation updated successfully");

        // Step 9: Return response
        return new ChatResponse(
                conversationId,
                message,
                response
        );
    }
}
