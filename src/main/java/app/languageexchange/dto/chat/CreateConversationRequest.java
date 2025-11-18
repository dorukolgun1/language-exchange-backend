package app.languageexchange.dto.chat;

import jakarta.validation.constraints.NotNull;

public record CreateConversationRequest(
        @NotNull Long participantId
) {}
