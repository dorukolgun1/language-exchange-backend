package app.languageexchange.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.HashMap;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class ChatWsController {

    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/conversations/{conversationId}/typing")
    public void typing(@DestinationVariable("conversationId") Long conversationId,
                       @Payload Map<String, Object> payload) {
        boolean typing = Boolean.TRUE.equals(payload.get("typing"));
        Map<String, Object> outbound = new HashMap<>();
        outbound.put("typing", typing);
        messagingTemplate.convertAndSend("/topic/conversations." + conversationId + ".typing", outbound);
    }

    @MessageMapping("/conversations/{conversationId}/read")
    public void read(@DestinationVariable("conversationId") Long conversationId,
                     @Payload Map<String, Object> payload) {
        Object lastRead = payload.get("lastReadMessageId");
        Map<String, Object> outbound = new HashMap<>();
        outbound.put("lastReadMessageId", lastRead);
        messagingTemplate.convertAndSend("/topic/conversations." + conversationId + ".read", outbound);
    }
}
