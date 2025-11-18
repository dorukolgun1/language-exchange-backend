package app.languageexchange.repository.jpa;

import app.languageexchange.entity.MessageEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface MessageRepository extends JpaRepository<MessageEntity, Long> {
    List<MessageEntity> findByConversationIdOrderByCreatedAtAsc(Long conversationId);
    Optional<MessageEntity> findTop1ByConversationIdOrderByCreatedAtDesc(Long conversationId);

    @Query("SELECT COUNT(m) FROM MessageEntity m WHERE m.conversationId = :conversationId AND m.senderId != :userId AND m.createdAt > :lastReadAt")
    long countUnreadMessages(@Param("conversationId") Long conversationId, 
                            @Param("userId") Long userId, 
                            @Param("lastReadAt") Instant lastReadAt);
    

    @Query("SELECT COUNT(m) FROM MessageEntity m WHERE m.conversationId = :conversationId AND m.senderId != :userId")
    long countAllMessagesFromOthers(@Param("conversationId") Long conversationId, 
                                    @Param("userId") Long userId);
}
