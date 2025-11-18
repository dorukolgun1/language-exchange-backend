package app.languageexchange.service.impl;

import app.languageexchange.domain.service.VideoCallService;
import app.languageexchange.dto.videocall.InitiateCallRequestDto;
import app.languageexchange.dto.videocall.InitiateCallResponseDto;
import app.languageexchange.dto.videocall.VideoCallTokenRequestDto;
import app.languageexchange.dto.videocall.VideoCallTokenResponseDto;
import app.languageexchange.exception.NotFoundException;
import app.languageexchange.exception.UnauthorizedException;
import app.languageexchange.repository.jpa.ConversationRepository;
import app.languageexchange.repository.jpa.UserRepository;
import io.agora.media.RtcTokenBuilder2;
import io.agora.media.RtcTokenBuilder2.Role;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class VideoCallServiceImpl implements VideoCallService {
    private final UserRepository userRepository;
    private final ConversationRepository conversationRepository;
    @Value("${agora.app-id}")
    private String appId;
    @Value("${agora.app-certificate}")
    private String appCertificate;
    @Value("${agora.token-expiration-seconds:3600}")
    private int tokenExpirationInSeconds;

    @Override
    public VideoCallTokenResponseDto generateToken(VideoCallTokenRequestDto request, Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new NotFoundException("User not found");
        }

        try {
            int timestamp = (int) (System.currentTimeMillis() / 1000);
            int privilegeExpiredTs = timestamp + tokenExpirationInSeconds;

            RtcTokenBuilder2 builder = new RtcTokenBuilder2();
            String token = builder.buildTokenWithUid(
                appId,
                appCertificate,
                request.getChannelName(),
                request.getUid(),
                Role.ROLE_PUBLISHER,
                privilegeExpiredTs,
                privilegeExpiredTs
            );

            log.info("Generated video call token for user {} in channel {}", userId, request.getChannelName());

            return new VideoCallTokenResponseDto(token, request.getChannelName(), request.getUid());
        } catch (Exception e) {
            log.error("Failed to generate Agora token", e);
            throw new RuntimeException("Failed to generate video call token", e);
        }
    }

    @Override
    public InitiateCallResponseDto initiateCall(InitiateCallRequestDto request, Long callerId) {
        if (!userRepository.existsById(callerId)) {
            throw new NotFoundException("Caller not found");
        }

        if (!userRepository.existsById(request.getRecipientId())) {
            throw new NotFoundException("Recipient not found");
        }

        var conversations = conversationRepository.findByUserAIdOrUserBId(callerId, callerId);
        var conversation = conversations.stream()
            .filter(c -> (c.getUserAId().equals(callerId) && c.getUserBId().equals(request.getRecipientId())) ||
                         (c.getUserBId().equals(callerId) && c.getUserAId().equals(request.getRecipientId())))
            .findFirst();
        
        if (conversation.isEmpty()) {
            throw new UnauthorizedException("No conversation exists with this user");
        }

        String channelName = "conversation_" + conversation.get().getId();

        log.info("User {} initiated call to user {} in channel {}", callerId, request.getRecipientId(), channelName);

        return new InitiateCallResponseDto(channelName);
    }
}

