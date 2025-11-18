package app.languageexchange.domain.service;

import app.languageexchange.dto.videocall.InitiateCallRequestDto;
import app.languageexchange.dto.videocall.InitiateCallResponseDto;
import app.languageexchange.dto.videocall.VideoCallTokenRequestDto;
import app.languageexchange.dto.videocall.VideoCallTokenResponseDto;

public interface VideoCallService {
    
    VideoCallTokenResponseDto generateToken(VideoCallTokenRequestDto request, Long userId);
    
    InitiateCallResponseDto initiateCall(InitiateCallRequestDto request, Long userId);
}

