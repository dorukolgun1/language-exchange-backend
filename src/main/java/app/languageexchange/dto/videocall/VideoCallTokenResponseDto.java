package app.languageexchange.dto.videocall;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VideoCallTokenResponseDto {
    private String token;
    private String channelName;
    private Integer uid;
}

