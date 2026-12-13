package com.nowshath.llm.chatbot.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;

import com.nowshath.llm.chatbot.dto.ChatRequest;
import com.nowshath.llm.chatbot.dto.ChatResponse;
import com.nowshath.llm.chatbot.service.ChatService;

class ChatControllerTest {
    @Test
    void passesOnlyAuthenticatedPrincipalAsFinancialContextOwner() {
        ChatService service=mock(ChatService.class);
        Authentication authentication=mock(Authentication.class);
        when(authentication.getName()).thenReturn("jwt-user-9");
        ChatRequest request=new ChatRequest(); request.setConversationId("c1"); request.setMessage("spending?");
        when(service.chat("c1","spending?","jwt-user-9"))
                .thenReturn(new ChatResponse("c1","spending?","unavailable"));

        ChatResponse result=new ChatController(service).chat(request,authentication);

        assertEquals("unavailable",result.getResponse());
        verify(service).chat("c1","spending?","jwt-user-9");
    }
}
