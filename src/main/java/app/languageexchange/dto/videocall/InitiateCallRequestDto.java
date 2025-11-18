package app.languageexchange.dto.videocall;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class InitiateCallRequestDto {
    @NotNull(message = "Recipient ID is required")
    private Long recipientId;
}

