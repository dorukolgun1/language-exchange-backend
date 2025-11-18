package app.languageexchange.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatWsControllerTest {

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private ChatWsController chatWsController;

    @Test
    void typing_WithTypingTrue_SendsTypingIndicator() {
        // Given
        Long conversationId = 1L;
        Map<String, Object> payload = new HashMap<>();
        payload.put("typing", true);

        // When
        chatWsController.typing(conversationId, payload);

        // Then
        ArgumentCaptor<String> destinationCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Map> messageCaptor = ArgumentCaptor.forClass(Map.class);
        
        verify(messagingTemplate).convertAndSend(destinationCaptor.capture(), messageCaptor.capture());
        
        assertEquals("/topic/conversations.1.typing", destinationCaptor.getValue());
        Map<String, Object> sentMessage = messageCaptor.getValue();
        assertTrue((Boolean) sentMessage.get("typing"));
    }

    @Test
    void read_WithLastReadMessageId_SendsReadReceipt() {
        // Given
        Long conversationId = 1L;
        Long lastReadMessageId = 123L;
        Map<String, Object> payload = new HashMap<>();
        payload.put("lastReadMessageId", lastReadMessageId);

        // When
        chatWsController.read(conversationId, payload);

        // Then
        ArgumentCaptor<String> destinationCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Map> messageCaptor = ArgumentCaptor.forClass(Map.class);
        
        verify(messagingTemplate).convertAndSend(destinationCaptor.capture(), messageCaptor.capture());
        
        assertEquals("/topic/conversations.1.read", destinationCaptor.getValue());
        Map<String, Object> sentMessage = messageCaptor.getValue();
        assertEquals(lastReadMessageId, sentMessage.get("lastReadMessageId"));
    }

}

