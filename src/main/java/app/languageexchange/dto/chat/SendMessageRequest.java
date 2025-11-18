package app.languageexchange.dto.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SendMessageRequest(
        @NotNull(message = "Conversation ID is required") 
        Long conversationId,
        
        @NotBlank(message = "Message text is required")
        @Size(min = 1, max = 4000, message = "Message must be between 1 and 4000 characters")
        String text
) {}
