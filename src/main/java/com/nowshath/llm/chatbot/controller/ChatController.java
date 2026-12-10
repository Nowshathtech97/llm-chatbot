
package com.nowshath.llm.chatbot.controller;

import com.nowshath.llm.chatbot.dto.ChatRequest;
import com.nowshath.llm.chatbot.dto.ChatResponse;
import com.nowshath.llm.chatbot.service.ChatService;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

@RestController
@RequestMapping("/api")
@Tag(
    name = "Chat Management",
    description = "APIs for interacting with the Gemini AI chatbot"
)
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/chat")
    @Operation(
        summary = "Send a message to AI",
        description = "Sends a message to Gemini AI using the "
                + "authenticated user's conversation memory.",
        requestBody = @RequestBody(
            description = "Chat message and optional conversation ID",
            required = true,
            content = @Content(
                schema = @Schema(implementation = ChatRequest.class)
            )
        )
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "AI response generated successfully."
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid chat request."
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Authentication required or access denied."
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Conversation not found or not accessible."
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Unexpected server or AI provider error."
        )
    })
    public ChatResponse chat(
            @Valid
            @org.springframework.web.bind.annotation.RequestBody
            ChatRequest request,
            Authentication authentication) {

        String userId = authentication.getName();

        return chatService.chat(
                request.getConversationId(),
                request.getMessage(),
                userId
        );
    }
}
