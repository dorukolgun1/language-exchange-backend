package app.languageexchange.controller;

import app.languageexchange.dto.chat.ConversationDto;
import app.languageexchange.dto.chat.CreateConversationRequest;
import app.languageexchange.dto.chat.MessageDto;
import app.languageexchange.dto.chat.SendMessageRequest;
import app.languageexchange.security.AuthUser;
import app.languageexchange.domain.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
@Tag(name = "Chat", description = "Chat and messaging endpoints")
public class ChatController {

    private final ChatService chat;

    @Operation(summary = "Create or get conversation", description = "Creates a new conversation or retrieves existing one between two users")
    @PostMapping("/conversations")
    public ResponseEntity<ConversationDto> create(@Valid @RequestBody CreateConversationRequest req) {
        var me = AuthUser.id();
        if (me == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(chat.createOrGetConversation(me, req.participantId()));
    }

    @Operation(summary = "Get all conversations", description = "Retrieves all conversations for current user with last message and unread count")
    @GetMapping("/conversations")
    public ResponseEntity<List<ConversationDto>> myConversations() {
        var me = AuthUser.id();
        if (me == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(chat.myConversations(me));
    }

    @Operation(summary = "Get conversation messages", description = "Fetches all messages in a conversation, ordered chronologically")
    @GetMapping("/conversations/{id}/messages")
    public ResponseEntity<List<MessageDto>> messages(@PathVariable("id") Long id) {
        var me = AuthUser.id();
        if (me == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(chat.messagesOf(me, id));
    }

    @Operation(summary = "Send a message", description = "Sends a message in a conversation and broadcasts it via WebSocket")
    @PostMapping("/messages")
    public ResponseEntity<MessageDto> send(@Valid @RequestBody SendMessageRequest req) {
        var me = AuthUser.id();
        if (me == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(chat.send(me, req));
    }
}
