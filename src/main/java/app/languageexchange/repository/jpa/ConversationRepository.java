package app.languageexchange.repository.jpa;

import app.languageexchange.entity.ConversationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConversationRepository extends JpaRepository<ConversationEntity, Long> {
    List<ConversationEntity> findByUserAIdOrUserBId(Long a, Long b);
    boolean existsByUserAIdAndUserBId(Long a, Long b);
    boolean existsByUserBIdAndUserAId(Long b, Long a);
}
