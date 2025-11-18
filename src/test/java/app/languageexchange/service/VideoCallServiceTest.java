package app.languageexchange.service;

import app.languageexchange.dto.videocall.InitiateCallRequestDto;
import app.languageexchange.dto.videocall.InitiateCallResponseDto;
import app.languageexchange.dto.videocall.VideoCallTokenRequestDto;
import app.languageexchange.dto.videocall.VideoCallTokenResponseDto;
import app.languageexchange.entity.ConversationEntity;
import app.languageexchange.entity.UserEntity;
import app.languageexchange.exception.NotFoundException;
import app.languageexchange.exception.UnauthorizedException;
import app.languageexchange.repository.jpa.ConversationRepository;
import app.languageexchange.repository.jpa.UserRepository;
import app.languageexchange.service.impl.VideoCallServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VideoCallServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private ConversationRepository conversationRepository;

    @InjectMocks
    private VideoCallServiceImpl videoCallService;

    private UserEntity user1;
    private UserEntity user2;
    private ConversationEntity conversation;

    @BeforeEach
    void setUp() {
        // Set test Agora credentials
        ReflectionTestUtils.setField(videoCallService, "appId", "test-app-id");
        ReflectionTestUtils.setField(videoCallService, "appCertificate", "test-certificate");
        ReflectionTestUtils.setField(videoCallService, "tokenExpirationInSeconds", 3600);

        user1 = UserEntity.builder()
                .id(1L)
                .displayName("User One")
                .build();

        user2 = UserEntity.builder()
                .id(2L)
                .displayName("User Two")
                .build();

        conversation = new ConversationEntity();
        conversation.setId(1L);
        conversation.setUserAId(1L);
        conversation.setUserBId(2L);
    }

    @Test
    void generateToken_WithValidData_ReturnsToken() {
        // Given
        VideoCallTokenRequestDto request = new VideoCallTokenRequestDto();
        request.setChannelName("test-channel");
        request.setUid(123);
        when(userRepository.existsById(1L)).thenReturn(true);

        // When
        VideoCallTokenResponseDto result = videoCallService.generateToken(request, 1L);

        // Then
        assertNotNull(result);
        assertNotNull(result.getToken());
        assertEquals("test-channel", result.getChannelName());
        assertEquals(123, result.getUid());
        verify(userRepository).existsById(1L);
    }

    @Test
    void initiateCall_WithValidConversation_ReturnsChannelName() {
        // Given
        InitiateCallRequestDto request = new InitiateCallRequestDto();
        request.setRecipientId(2L);
        when(userRepository.existsById(1L)).thenReturn(true);
        when(userRepository.existsById(2L)).thenReturn(true);
        when(conversationRepository.findByUserAIdOrUserBId(1L, 1L)).thenReturn(List.of(conversation));

        // When
        InitiateCallResponseDto result = videoCallService.initiateCall(request, 1L);

        // Then
        assertNotNull(result);
        assertNotNull(result.getChannelName());
        assertTrue(result.getChannelName().startsWith("conversation_"));
        verify(userRepository).existsById(1L);
        verify(userRepository).existsById(2L);
        verify(conversationRepository).findByUserAIdOrUserBId(1L, 1L);
    }

}

