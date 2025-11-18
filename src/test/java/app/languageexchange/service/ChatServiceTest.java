package app.languageexchange.service;

import app.languageexchange.dto.chat.ConversationDto;
import app.languageexchange.dto.chat.MessageDto;
import app.languageexchange.dto.chat.SendMessageRequest;
import app.languageexchange.entity.ConversationEntity;
import app.languageexchange.entity.MessageEntity;
import app.languageexchange.entity.UserConversationMetaEntity;
import app.languageexchange.entity.UserEntity;
import app.languageexchange.repository.jpa.ConversationRepository;
import app.languageexchange.repository.jpa.MessageRepository;
import app.languageexchange.repository.jpa.UserConversationMetaRepository;
import app.languageexchange.repository.jpa.UserRepository;
import app.languageexchange.service.impl.ChatServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private ConversationRepository conversationRepo;

    @Mock
    private MessageRepository messageRepo;

    @Mock
    private UserRepository userRepo;

    @Mock
    private UserConversationMetaRepository metaRepo;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private ChatServiceImpl chatService;

    private UserEntity user1;
    private UserEntity user2;
    private ConversationEntity conversation;
    private MessageEntity message;

    @BeforeEach
    void setUp() {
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

        message = new MessageEntity();
        message.setId(1L);
        message.setConversationId(1L);
        message.setSenderId(1L);
        message.setText("Hello");
        message.setCreatedAt(Instant.now());
    }

    @Test
    void createOrGetConversation_WithNewConversation_CreatesConversation() {
        // Given
        when(conversationRepo.findByUserAIdOrUserBId(anyLong(), anyLong())).thenReturn(List.of());
        when(conversationRepo.save(any(ConversationEntity.class))).thenReturn(conversation);
        when(userRepo.findById(2L)).thenReturn(Optional.of(user2));
        when(messageRepo.findTop1ByConversationIdOrderByCreatedAtDesc(anyLong())).thenReturn(Optional.empty());
        when(metaRepo.findByConversationIdAndUserId(anyLong(), anyLong())).thenReturn(Optional.empty());
        when(messageRepo.countAllMessagesFromOthers(anyLong(), anyLong())).thenReturn(0L);

        // When
        ConversationDto result = chatService.createOrGetConversation(1L, 2L);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.id());
        assertEquals(2L, result.participantId());
        assertEquals("User Two", result.participantName());
        verify(conversationRepo).save(any(ConversationEntity.class));
        verify(metaRepo, times(2)).save(any(UserConversationMetaEntity.class));
    }

    @Test
    void createOrGetConversation_WithExistingConversation_ReturnsExisting() {
        // Given
        UserConversationMetaEntity meta = UserConversationMetaEntity.builder()
                .conversationId(1L)
                .userId(1L)
                .lastReadAt(Instant.now())
                .build();
        when(conversationRepo.findByUserAIdOrUserBId(anyLong(), anyLong())).thenReturn(List.of(conversation));
        when(userRepo.findById(2L)).thenReturn(Optional.of(user2));
        when(messageRepo.findTop1ByConversationIdOrderByCreatedAtDesc(anyLong())).thenReturn(Optional.of(message));
        when(metaRepo.findByConversationIdAndUserId(anyLong(), anyLong())).thenReturn(Optional.of(meta));
        when(messageRepo.countUnreadMessages(anyLong(), anyLong(), any())).thenReturn(0L);

        // When
        ConversationDto result = chatService.createOrGetConversation(1L, 2L);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.id());
        verify(conversationRepo, never()).save(any(ConversationEntity.class));
        verify(messageRepo).countUnreadMessages(anyLong(), anyLong(), any());
    }

    @Test
    void myConversations_WithMessages_ReturnsOnlyConversationsWithMessages() {
        // Given
        UserConversationMetaEntity meta = UserConversationMetaEntity.builder()
                .conversationId(1L)
                .userId(1L)
                .lastReadAt(Instant.now())
                .build();
        when(conversationRepo.findByUserAIdOrUserBId(anyLong(), anyLong())).thenReturn(List.of(conversation));
        when(userRepo.findById(2L)).thenReturn(Optional.of(user2));
        when(messageRepo.findTop1ByConversationIdOrderByCreatedAtDesc(anyLong())).thenReturn(Optional.of(message));
        when(metaRepo.findByConversationIdAndUserId(anyLong(), anyLong())).thenReturn(Optional.of(meta));
        when(messageRepo.countUnreadMessages(anyLong(), anyLong(), any())).thenReturn(0L);

        // When
        List<ConversationDto> result = chatService.myConversations(1L);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).id());
        verify(messageRepo).countUnreadMessages(anyLong(), anyLong(), any());
    }

    @Test
    void messagesOf_WithValidConversation_ReturnsMessages() {
        // Given
        when(conversationRepo.findById(1L)).thenReturn(Optional.of(conversation));
        when(messageRepo.findByConversationIdOrderByCreatedAtAsc(1L)).thenReturn(List.of(message));
        when(metaRepo.findByConversationIdAndUserId(anyLong(), anyLong())).thenReturn(Optional.empty());

        // When
        List<MessageDto> result = chatService.messagesOf(1L, 1L);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Hello", result.get(0).text());
        verify(metaRepo).save(any(UserConversationMetaEntity.class)); // Mark as read
    }

    @Test
    void send_WithValidData_SendsMessage() {
        // Given
        SendMessageRequest request = new SendMessageRequest(1L, "Hello");
        when(conversationRepo.findById(1L)).thenReturn(Optional.of(conversation));
        when(messageRepo.save(any(MessageEntity.class))).thenReturn(message);

        // When
        MessageDto result = chatService.send(1L, request);

        // Then
        assertNotNull(result);
        assertEquals("Hello", result.text());
        assertEquals(1L, result.senderId());
        verify(messageRepo).save(any(MessageEntity.class));
        verify(messagingTemplate).convertAndSend(anyString(), any(MessageDto.class));
    }

}

