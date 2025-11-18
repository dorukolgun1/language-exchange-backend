package app.languageexchange.repository.jpa;

import app.languageexchange.entity.UserConversationMetaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;

public interface UserConversationMetaRepository extends JpaRepository<UserConversationMetaEntity, Long> {
    Optional<UserConversationMetaEntity> findByConversationIdAndUserId(Long conversationId, Long userId);

    @Modifying
    @Query("UPDATE UserConversationMetaEntity u SET u.lastReadAt = :timestamp " +
            "WHERE u.conversationId = :conversationId " +
            "AND u.userId = :userId")
    int updateLastReadAt(Long conversationId, Long userId, Instant timestamp);
}
