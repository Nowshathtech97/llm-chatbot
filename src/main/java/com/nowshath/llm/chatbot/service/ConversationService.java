
package com.nowshath.llm.chatbot.service;

import com.nowshath.llm.chatbot.dto.ConversationMessage;
import com.nowshath.llm.chatbot.dto.ConversationSummary;
import com.nowshath.llm.chatbot.dto.ConversationPageResponse;
import com.nowshath.llm.chatbot.repository.ConversationRepository;

import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.memory.repository.jdbc.JdbcChatMemoryRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class ConversationService {

    private final ChatMemory chatMemory;
    private final ConversationRepository conversationRepository;

    public ConversationService(
            ChatMemory chatMemory,
            ConversationRepository conversationRepository) {

        this.chatMemory = chatMemory;
        this.conversationRepository = conversationRepository;
    }

    // Get conversation history only if it belongs to the user
    public List<ConversationMessage> getConversation(
            String conversationId,
            String userId) {

        String title =
                conversationRepository.getConversationTitleOrNull(
                        conversationId,
                        userId
                );

        if (title == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Conversation not found"
            );
        }

        List<Message> messages = chatMemory.get(conversationId);

        return messages.stream()
                .map(this::convertMessage)
                .toList();
    }

    // Get conversations belonging to a specific user
    public ConversationPageResponse getAllConversations(
            String userId,
            String search,
            int page,
            int size,
            String sort) {

        // Validate page and size
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page must be 0 or greater and size must be between 1 and 100"
            );
        }

        // Validate sorting option
        if (sort == null || sort.isBlank()) {
            sort = "newest";
        }

        sort = sort.trim().toLowerCase();

        if (!sort.equals("newest")
                && !sort.equals("oldest")
                && !sort.equals("alphabetical")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid sort value. Use newest, oldest or alphabetical"
            );
        }

        // Calculate offset safely
        long offsetValue = (long) page * size;

        if (offsetValue > Integer.MAX_VALUE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page value is too large"
            );
        }

        int offset = (int) offsetValue;

        // Check whether search is provided
        boolean hasSearch =
                search != null && !search.isBlank();

        List<Map<String, Object>> rows;
        long totalElements;

        if (hasSearch) {

            String searchTerm = search.trim();

            // Search only this user's conversations
            rows = conversationRepository.searchConversations(
                    userId,
                    searchTerm,
                    size,
                    offset,
                    sort
            );

            // Count only this user's matching conversations
            totalElements =
                    conversationRepository.countSearchConversations(
                            userId,
                            searchTerm
                    );

        } else {

            // Fetch only this user's conversations
            rows = conversationRepository.getAllConversations(
                    userId,
                    size,
                    offset,
                    sort
            );

            // Count only this user's conversations
            totalElements =
                    conversationRepository.countAllConversations(userId);
        }

        // Convert database rows into DTOs
        List<ConversationSummary> conversations = rows.stream()
                .map(row -> new ConversationSummary(
                        row.get("conversation_id").toString(),
                        row.get("title").toString(),
                        row.get("created_at").toString(),
                        row.get("updated_at").toString()
                ))
                .toList();

        // Calculate total pages
        int totalPages =
                (int) Math.ceil((double) totalElements / size);

        return new ConversationPageResponse(
                conversations,
                page,
                size,
                totalElements,
                totalPages
        );
    }

    // Delete conversation only if it belongs to the user
    public void deleteConversation(
            String conversationId,
            String userId) {

        String title =
                conversationRepository.getConversationTitleOrNull(
                        conversationId,
                        userId
                );

        if (title == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Conversation not found"
            );
        }

        // Clear Spring AI chat memory after ownership verification
        chatMemory.clear(conversationId);

        // Delete only this user's conversation metadata
        conversationRepository.deleteConversation(
                conversationId,
                userId
        );
    }

    // Convert Spring AI message into DTO
    private ConversationMessage convertMessage(Message message) {

        String role = message.getMessageType()
                .name()
                .toLowerCase();

        String text = message.getText();

        Instant timestamp = (Instant) message.getMetadata()
                .get(JdbcChatMemoryRepository.CONVERSATION_TS);

        String timestampValue =
                timestamp != null ? timestamp.toString() : null;

        return new ConversationMessage(
                role,
                text,
                timestampValue
        );
    }
}
