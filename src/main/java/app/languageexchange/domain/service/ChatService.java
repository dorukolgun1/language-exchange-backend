package app.languageexchange.domain.service;

import app.languageexchange.dto.chat.ConversationDto;
import app.languageexchange.dto.chat.MessageDto;
import app.languageexchange.dto.chat.SendMessageRequest;

import java.util.List;

public interface ChatService {
    ConversationDto createOrGetConversation(Long currentUserId, Long otherUserId);
    List<ConversationDto> myConversations(Long userId);
    List<MessageDto> messagesOf(Long userId, Long conversationId);
    MessageDto send(Long senderId, SendMessageRequest req);
}
