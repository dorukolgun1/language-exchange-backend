package app.languageexchange.dto.videocall;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class VideoCallTokenRequestDto {
    @NotBlank(message = "Channel name is required")
    private String channelName;

    @NotNull(message = "UID is required")
    private Integer uid;
}

