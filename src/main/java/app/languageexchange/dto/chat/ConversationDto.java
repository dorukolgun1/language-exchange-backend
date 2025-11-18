package app.languageexchange.dto.chat;

import java.time.Instant;

public record ConversationDto(
        Long id,
        Long participantId,
        String participantName,
        String participantProfilePhotoUrl,
        String lastMessage,
        Instant lastMessageTime,
        Integer unreadCount
) {}
