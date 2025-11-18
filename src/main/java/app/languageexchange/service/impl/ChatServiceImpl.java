package app.languageexchange.service.impl;

import app.languageexchange.dto.chat.ConversationDto;
import app.languageexchange.dto.chat.MessageDto;
import app.languageexchange.dto.chat.SendMessageRequest;
import app.languageexchange.entity.ConversationEntity;
import app.languageexchange.entity.MessageEntity;
import app.languageexchange.entity.UserConversationMetaEntity;
import app.languageexchange.repository.jpa.ConversationRepository;
import app.languageexchange.repository.jpa.MessageRepository;
import app.languageexchange.repository.jpa.UserConversationMetaRepository;
import app.languageexchange.repository.jpa.UserRepository;
import app.languageexchange.domain.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private final ConversationRepository conversationRepo;
    private final MessageRepository messageRepo;
    private final UserRepository userRepo;
    private final UserConversationMetaRepository metaRepo;

    private final SimpMessagingTemplate messagingTemplate;

    @Override
    public ConversationDto createOrGetConversation(Long currentUserId, Long otherUserId) {
        var existing = conversationRepo.findByUserAIdOrUserBId(currentUserId, currentUserId).stream()
                .filter(c -> (c.getUserAId().equals(currentUserId) && c.getUserBId().equals(otherUserId))
                        || (c.getUserBId().equals(currentUserId) && c.getUserAId().equals(otherUserId)))
                .findFirst().orElse(null);

        var c = existing;
        if (c == null) {
            c = new ConversationEntity();
            c.setUserAId(currentUserId);
            c.setUserBId(otherUserId);
            c = conversationRepo.save(c);
            
            Instant now = Instant.now();
            metaRepo.save(UserConversationMetaEntity.builder()
                    .conversationId(c.getId())
                    .userId(currentUserId)
                    .lastReadAt(now)
                    .build());
            metaRepo.save(UserConversationMetaEntity.builder()
                    .conversationId(c.getId())
                    .userId(otherUserId)
                    .lastReadAt(now)
                    .build());
        }
        var other = userRepo.findById(c.otherOf(currentUserId)).orElse(null);
        var last = lastMessage(c.getId());
        int unreadCount = getUnreadCount(c.getId(), currentUserId);
        
        return new ConversationDto(
                c.getId(),
                other != null ? other.getId() : null,
                other != null ? other.getDisplayName() : null,
                other != null ? other.getProfilePhotoUrl() : null,
                last != null ? last.text() : null,
                last != null ? last.createdAt() : null,
                unreadCount
        );
    }

    @Override
    public List<ConversationDto> myConversations(Long userId) {
        var list = conversationRepo.findByUserAIdOrUserBId(userId, userId);
        return list.stream()
                .map(c -> {
                    var other = userRepo.findById(c.otherOf(userId)).orElse(null);
                    var last = lastMessage(c.getId());
                    int unreadCount = getUnreadCount(c.getId(), userId);
                    return new ConversationDto(
                            c.getId(),
                            other != null ? other.getId() : null,
                            other != null ? other.getDisplayName() : null,
                            other != null ? other.getProfilePhotoUrl() : null,
                            last != null ? last.text() : null,
                            last != null ? last.createdAt() : null,
                            unreadCount
                    );
                })
                .filter(dto -> dto.lastMessageTime() != null)
                .sorted(Comparator.comparing((ConversationDto d) -> d.lastMessageTime() == null ? 0 : d.lastMessageTime().toEpochMilli()).reversed())
                .toList();
    }


    @Override
    @Transactional
    public List<MessageDto> messagesOf(Long userId, Long conversationId) {
        var c = conversationRepo.findById(conversationId)
                .orElseThrow(() -> new IllegalArgumentException("Conversation not found"));
        if (!userId.equals(c.getUserAId()) && !userId.equals(c.getUserBId())) {
            throw new IllegalArgumentException("Forbidden");
        }
        
        markAsRead(conversationId, userId);
        
        return messageRepo.findByConversationIdOrderByCreatedAtAsc(conversationId)
                .stream()
                .map(m -> new MessageDto(m.getId(), m.getConversationId(), m.getSenderId(), m.getText(), m.getCreatedAt()))
                .toList();
    }


    @Override
    public MessageDto send(Long senderId, SendMessageRequest req) {
        var c = conversationRepo.findById(req.conversationId())
                .orElseThrow(() -> new IllegalArgumentException("Conversation not found"));
        if (!senderId.equals(c.getUserAId()) && !senderId.equals(c.getUserBId())) {
            throw new IllegalArgumentException("Forbidden");
        }
        var m = new MessageEntity();
        m.setConversationId(req.conversationId());
        m.setSenderId(senderId);
        m.setText(req.text());
        var saved = messageRepo.save(m);
        var dto = new MessageDto(saved.getId(), saved.getConversationId(), saved.getSenderId(), saved.getText(), saved.getCreatedAt());
        messagingTemplate.convertAndSend("/topic/conversations." + saved.getConversationId(), dto);
        return dto;
    }

    private MessageDto lastMessage(Long conversationId) {
        return messageRepo.findTop1ByConversationIdOrderByCreatedAtDesc(conversationId)
                .map(m -> new MessageDto(
                        m.getId(), m.getConversationId(), m.getSenderId(), m.getText(), m.getCreatedAt()
                )).orElse(null);
    }


    private int getUnreadCount(Long conversationId, Long userId) {
        var meta = metaRepo.findByConversationIdAndUserId(conversationId, userId);
        if (meta.isEmpty()) {
            return (int) messageRepo.countAllMessagesFromOthers(conversationId, userId);
        }

        Instant lastReadAt = meta.get().getLastReadAt();
        return (int) messageRepo.countUnreadMessages(conversationId, userId, lastReadAt);
    }


    private void markAsRead(Long conversationId, Long userId) {
        var meta = metaRepo.findByConversationIdAndUserId(conversationId, userId);
        Instant now = Instant.now();
        
        if (meta.isPresent()) {
            metaRepo.updateLastReadAt(conversationId, userId, now);
        } else {
            metaRepo.save(UserConversationMetaEntity.builder()
                    .conversationId(conversationId).userId(userId).lastReadAt(now).build());
        }
    }
}
