
package com.nowshath.llm.chatbot.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.repository.ConversationRepository;

@ExtendWith(MockitoExtension.class)
class ConversationServiceTest {

    @Mock
    private ChatMemory chatMemory;

    @Mock
    private ConversationRepository conversationRepository;

    @InjectMocks
    private ConversationService conversationService;

    @Test
    void getConversationWhenNotOwnedShouldFail() {

        when(conversationRepository.getConversationTitleOrNull(
                "conversation-123", "user-123"))
                .thenReturn(null);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> conversationService.getConversation(
                        "conversation-123", "user-123")
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verifyNoInteractions(chatMemory);
    }

    @Test
    void getAllConversationsWithInvalidPageShouldFail() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> conversationService.getAllConversations(
                        "user-123", null, -1, 10, "newest")
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verifyNoInteractions(conversationRepository);
    }

    @Test
    void getAllConversationsWithInvalidSortShouldFail() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> conversationService.getAllConversations(
                        "user-123", null, 0, 10, "invalid")
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verifyNoInteractions(conversationRepository);
    }

    @Test
    void getAllConversationsSuccessfully() {

        when(conversationRepository.getAllConversations(
                "user-123", 10, 0, "newest"))
                .thenReturn(List.of());

        when(conversationRepository.countAllConversations("user-123"))
                .thenReturn(0);

        var response = conversationService.getAllConversations(
                "user-123", null, 0, 10, "newest");

        assertEquals(0, response.getPage());
        assertEquals(10, response.getSize());
        assertEquals(0L, response.getTotalElements());
        assertEquals(0, response.getTotalPages());

        verify(conversationRepository)
                .getAllConversations("user-123", 10, 0, "newest");
    }
}
