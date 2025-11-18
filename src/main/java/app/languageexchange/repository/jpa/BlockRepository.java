package app.languageexchange.repository.jpa;

import app.languageexchange.entity.BlockEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface BlockRepository extends JpaRepository<BlockEntity, Long> {

    boolean existsByBlockerIdAndBlockedId(Long blockerId, Long blockedId);

    Optional<BlockEntity> findByBlockerIdAndBlockedId(Long blockerId, Long blockedId);
    @Query("SELECT b.blockedId FROM BlockEntity b WHERE b.blockerId = :blockerId")
    List<Long> findBlockedUserIdsByBlockerId(Long blockerId);

    @Query("SELECT b.blockerId FROM BlockEntity b WHERE b.blockedId = :blockedId")
    List<Long> findBlockerIdsByBlockedId(Long blockedId);
}

