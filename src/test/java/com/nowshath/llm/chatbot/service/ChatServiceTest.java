
package com.nowshath.llm.chatbot.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.ai.AiProvider;
import com.nowshath.llm.chatbot.ai.FinancialContextService;
import com.nowshath.llm.chatbot.dto.ChatResponse;
import com.nowshath.llm.chatbot.repository.ConversationRepository;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private AiProvider aiProvider;

    @Mock
    private FinancialContextService financialContextService;

    @Mock
    private ConversationRepository conversationRepository;

    @InjectMocks
    private ChatService chatService;

    @Test
    void createNewConversationSuccessfully() {

        when(financialContextService.buildContext("user-123"))
                .thenReturn("Authenticated USD context");

        when(aiProvider.generateResponse(
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.eq("Hello"),
                org.mockito.ArgumentMatchers.eq("Authenticated USD context")))
                .thenReturn("Hello! How can I help you?");

        ChatResponse response = chatService.chat(
                null,
                "Hello",
                "user-123"
        );

        assertNotNull(response);
        assertNotNull(response.getConversationId());

        assertEquals("Hello", response.getMessage());
        assertEquals(
                "Hello! How can I help you?",
                response.getResponse()
        );

        verify(conversationRepository).createConversation(
                response.getConversationId(),
                "Hello",
                "user-123"
        );

        verify(conversationRepository).updateConversationTimestamp(
                response.getConversationId(),
                "user-123"
        );
        verify(financialContextService).buildContext("user-123");
    }

    @Test
    void existingConversationSuccessfully() {

        when(conversationRepository.getConversationTitleOrNull(
                "conversation-123",
                "user-123"))
                .thenReturn("My Conversation");

        when(aiProvider.generateResponse(
                org.mockito.ArgumentMatchers.eq("conversation-123"),
                org.mockito.ArgumentMatchers.eq("Explain Java"),
                org.mockito.ArgumentMatchers.any()))
                .thenReturn("Java is a programming language.");

        ChatResponse response = chatService.chat(
                "conversation-123",
                "Explain Java",
                "user-123"
        );

        assertEquals("conversation-123", response.getConversationId());
        assertEquals("Explain Java", response.getMessage());

        assertEquals(
                "Java is a programming language.",
                response.getResponse()
        );

        verify(conversationRepository).updateConversationTimestamp(
                "conversation-123",
                "user-123"
        );
    }

    @Test
    void conversationNotOwnedByUserShouldFail() {

        when(conversationRepository.getConversationTitleOrNull(
                "conversation-123",
                "user-123"))
                .thenReturn(null);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> chatService.chat(
                        "conversation-123",
                        "Hello",
                        "user-123"
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verifyNoInteractions(aiProvider);
    }

    @Test
    void defaultConversationTitleShouldBeUpdated() {

        when(conversationRepository.getConversationTitleOrNull(
                "conversation-123",
                "user-123"))
                .thenReturn("New Conversation");

        when(aiProvider.generateResponse(
                org.mockito.ArgumentMatchers.eq("conversation-123"),
                org.mockito.ArgumentMatchers.eq("My first question"),
                org.mockito.ArgumentMatchers.any()))
                .thenReturn("Here is the answer.");

        chatService.chat(
                "conversation-123",
                "My first question",
                "user-123"
        );

        verify(conversationRepository).updateConversationTitle(
                "conversation-123",
                "My first question",
                "user-123"
        );
    }
}
