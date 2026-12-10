
package com.nowshath.llm.chatbot.controller;

import com.nowshath.llm.chatbot.dto.ConversationMessage;
import com.nowshath.llm.chatbot.dto.ConversationPageResponse;
import com.nowshath.llm.chatbot.dto.ConversationResponse;
import com.nowshath.llm.chatbot.repository.ConversationRepository;
import com.nowshath.llm.chatbot.service.ConversationService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/conversations")
@Tag(
    name = "Conversation Management",
    description = "APIs to create, retrieve, search and delete conversations"
)
public class ConversationController {

    private final ConversationService conversationService;
    private final ConversationRepository conversationRepository;

    public ConversationController(
            ConversationService conversationService,
            ConversationRepository conversationRepository) {

        this.conversationService = conversationService;
        this.conversationRepository = conversationRepository;
    }

    @PostMapping
    @Operation(
        summary = "Create a new conversation",
        description = "Creates a new conversation for the authenticated user."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Conversation created successfully."),
        @ApiResponse(responseCode = "403", description = "Authentication required.")
    })
    public ConversationResponse createConversation(
            Authentication authentication) {

        String userId = authentication.getName();
        String conversationId = UUID.randomUUID().toString();

        conversationRepository.createConversation(
                conversationId,
                "New Conversation",
                userId
        );

        return new ConversationResponse(
                conversationId,
                List.of()
        );
    }

    @GetMapping
    @Operation(
        summary = "Get all conversations",
        description = "Retrieves the authenticated user's conversations "
                + "with optional search, pagination and sorting."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Conversations retrieved successfully."),
        @ApiResponse(responseCode = "400", description = "Invalid pagination or sorting parameters."),
        @ApiResponse(responseCode = "403", description = "Authentication required.")
    })
    public ConversationPageResponse getAllConversations(

            @Parameter(description = "Search conversations by title")
            @RequestParam(required = false) String search,

            @Parameter(description = "Page number (starts from 0)")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Number of conversations per page")
            @RequestParam(defaultValue = "10") int size,

            @Parameter(description = "Sort order: newest, oldest or alphabetical")
            @RequestParam(defaultValue = "newest") String sort,

            Authentication authentication) {

        String userId = authentication.getName();

        return conversationService.getAllConversations(
                userId,
                search,
                page,
                size,
                sort
        );
    }

    @GetMapping("/{conversationId}")
    @Operation(
        summary = "Get conversation history",
        description = "Retrieves messages only if the conversation "
                + "belongs to the authenticated user."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Conversation history retrieved successfully."),
        @ApiResponse(responseCode = "403", description = "Authentication required."),
        @ApiResponse(responseCode = "404", description = "Conversation not found or not accessible.")
    })
    public ConversationResponse getConversation(

            @Parameter(description = "Unique ID of the conversation")
            @PathVariable String conversationId,

            Authentication authentication) {

        String userId = authentication.getName();

        List<ConversationMessage> messages =
                conversationService.getConversation(
                        conversationId,
                        userId
                );

        return new ConversationResponse(
                conversationId,
                messages
        );
    }

    @DeleteMapping("/{conversationId}")
    @Operation(
        summary = "Delete a conversation",
        description = "Deletes the authenticated user's conversation "
                + "and its associated chat memory."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Conversation deleted successfully."),
        @ApiResponse(responseCode = "403", description = "Authentication required."),
        @ApiResponse(responseCode = "404", description = "Conversation not found or not accessible.")
    })
    public ResponseEntity<Void> deleteConversation(

            @Parameter(description = "Unique ID of the conversation to delete")
            @PathVariable String conversationId,

            Authentication authentication) {

        String userId = authentication.getName();

        conversationService.deleteConversation(
                conversationId,
                userId
        );

        return ResponseEntity.noContent().build();
    }
}
