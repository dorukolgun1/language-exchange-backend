package app.languageexchange.dto.chat;

import java.time.Instant;

public record MessageDto(
        Long id,
        Long conversationId,
        Long senderId,
        String text,
        Instant createdAt
) {}
