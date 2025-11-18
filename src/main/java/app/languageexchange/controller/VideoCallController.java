package app.languageexchange.controller;

import app.languageexchange.domain.service.VideoCallService;
import app.languageexchange.dto.videocall.InitiateCallRequestDto;
import app.languageexchange.dto.videocall.InitiateCallResponseDto;
import app.languageexchange.dto.videocall.VideoCallTokenRequestDto;
import app.languageexchange.dto.videocall.VideoCallTokenResponseDto;
import app.languageexchange.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/videocall")
@RequiredArgsConstructor
@Tag(name = "Video Call", description = "Video call endpoints")
@SecurityRequirement(name = "bearer-jwt")
public class VideoCallController {

    private final VideoCallService videoCallService;

    @PostMapping("/token")
    @Operation(summary = "Generate Agora token for video call")
    public ResponseEntity<VideoCallTokenResponseDto> generateToken(
        @Valid @RequestBody VideoCallTokenRequestDto request
    ) {
        Long userId = AuthUser.id();
        VideoCallTokenResponseDto response = videoCallService.generateToken(request, userId);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/initiate")
    @Operation(summary = "Initiate a video call with another user")
    public ResponseEntity<InitiateCallResponseDto> initiateCall(
        @Valid @RequestBody InitiateCallRequestDto request
    ) {
        Long userId = AuthUser.id();
        InitiateCallResponseDto response = videoCallService.initiateCall(request, userId);
        return ResponseEntity.ok(response);
    }
}

