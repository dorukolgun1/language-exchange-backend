package app.languageexchange.repository.jpa;

import app.languageexchange.domain.enums.MatchType;
import app.languageexchange.entity.MatchEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface MatchRepository extends JpaRepository<MatchEntity, Long> {
    boolean existsByUserAIdAndUserBIdAndType(Long userAId, Long userBId, MatchType type);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM MatchEntity m WHERE m.userAId = :userAId AND m.userBId = :userBId AND m.type = :type")
    Optional<MatchEntity> findByUserAIdAndUserBIdAndTypeWithLock(Long userAId, Long userBId, MatchType type);
    Optional<MatchEntity> findByUserAIdAndUserBIdAndType(Long userAId, Long userBId, MatchType type);
    List<MatchEntity> findByUserAIdOrUserBIdAndType(Long userAId, Long userBId, MatchType type);
    @Query("""
           select m.userBId from MatchEntity m
           where m.userAId = :meId
             and m.type in (app.languageexchange.domain.enums.MatchType.LIKE,
                            app.languageexchange.domain.enums.MatchType.PASS,
                            app.languageexchange.domain.enums.MatchType.MATCH)
           """)
    List<Long> findAllSwipedTargets(Long meId);

    @Query("""
           select u.id from UserEntity u
           where u.id <> :meId
             and u.id not in :exclude
           """)
    List<Long> findCandidateUserIds(Long meId, List<Long> exclude);
    void deleteByUserAIdAndUserBIdAndType(Long userAId, Long userBId, MatchType type);

    @Query("SELECT COUNT(m) FROM MatchEntity m WHERE m.type = :type")
    long countByType(MatchType type);
}
