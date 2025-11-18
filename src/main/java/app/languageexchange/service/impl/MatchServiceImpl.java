package app.languageexchange.service.impl;

import app.languageexchange.domain.enums.Language;
import app.languageexchange.domain.enums.MatchType;
import app.languageexchange.domain.enums.ProficiencyLevel;
import app.languageexchange.domain.service.MatchService;
import app.languageexchange.dto.match.MatchDto;
import app.languageexchange.dto.user.UserProfileDto;
import app.languageexchange.entity.ConversationEntity;
import app.languageexchange.entity.MatchEntity;
import app.languageexchange.entity.UserEntity;
import app.languageexchange.repository.jpa.BlockRepository;
import app.languageexchange.repository.jpa.ConversationRepository;
import app.languageexchange.repository.jpa.MatchRepository;
import app.languageexchange.repository.jpa.UserRepository;
import app.languageexchange.metrics.DomainMetrics;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MatchServiceImpl implements MatchService {

    private final UserRepository userRepository;
    private final MatchRepository matchRepository;
    private final ConversationRepository conversationRepository;
    private final BlockRepository blockRepository;
    private final DomainMetrics domainMetrics;

    @Override
    @Transactional(readOnly = true)
    public List<UserProfileDto> discover(Long meId, int limit, List<String> known,
                                         List<String> learning, String minLevel, String maxLevel) {
        UserEntity me = userRepository.findById(meId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        List<Long> exclude = new ArrayList<>(matchRepository.findAllSwipedTargets(meId));
        List<Long> blockedIds = blockRepository.findBlockedUserIdsByBlockerId(meId);
        List<Long> blockerIds = blockRepository.findBlockerIdsByBlockedId(meId);
        exclude.addAll(blockedIds);
        exclude.addAll(blockerIds);
        
        List<Long> candidateIds;
        if (exclude.isEmpty()) {
            candidateIds = userRepository.findByIdNot(meId).stream()
                    .map(UserEntity::getId)
                    .toList();
        } else {
            candidateIds = matchRepository.findCandidateUserIds(meId, exclude);
        }
        
        if (candidateIds.isEmpty()) {
            return List.of();
        }
        
        List<UserEntity> candidates = userRepository.findAllById(candidateIds);
        
        if (candidates.isEmpty()) {
            return List.of();
        }

        Set<Language> knownLanguages = known != null && !known.isEmpty()
                ? known.stream().map(Language::valueOf).collect(Collectors.toSet())
                : null;
        Set<Language> learningLanguages = learning != null && !learning.isEmpty()
                ? learning.stream().map(Language::valueOf).collect(Collectors.toSet())
                : null;
        ProficiencyLevel minProfLevel = parseLevel(minLevel);
        ProficiencyLevel maxProfLevel = parseLevel(maxLevel);

        return candidates.stream()
                .filter(user -> knownLanguages == null || !Collections.disjoint(user.getKnownLanguages(), knownLanguages))
                .filter(user -> learningLanguages == null || !Collections.disjoint(user.getLearningLanguages(), learningLanguages))
                .filter(user -> matchesProficiencyRange(user, minProfLevel, maxProfLevel))
                .limit(limit)
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional
    public MatchDto like(Long meId, Long targetUserId) {
        if (Objects.equals(meId, targetUserId)) {
            throw new IllegalArgumentException("Cannot like yourself");
        }

        Long smallerId = Math.min(meId, targetUserId);
        Long largerId = Math.max(meId, targetUserId);

        Optional<MatchEntity> forwardLike = matchRepository
                .findByUserAIdAndUserBIdAndTypeWithLock(smallerId, largerId, MatchType.LIKE);
        Optional<MatchEntity> reverseLike = matchRepository
                .findByUserAIdAndUserBIdAndTypeWithLock(largerId, smallerId, MatchType.LIKE);

        boolean isMeSmaller = Objects.equals(meId, smallerId);
        Optional<MatchEntity> myLike = isMeSmaller ? forwardLike : reverseLike;
        Optional<MatchEntity> theirLike = isMeSmaller ? reverseLike : forwardLike;

        if (myLike.isEmpty()) {
            matchRepository.save(MatchEntity.builder()
                    .userAId(meId).userBId(targetUserId).type(MatchType.LIKE).build());
        }

        UserEntity other = userRepository.findById(targetUserId)
                .orElseThrow(() -> new IllegalArgumentException("Other user not found"));

        if (theirLike.isPresent()) {
            boolean isNewMatch = createMatch(meId, targetUserId);
            if (isNewMatch) {
                domainMetrics.incMatchesCreated();
            }
            return new MatchDto(theirLike.get().getId(), other.getId(), other.getDisplayName(), other.getProfilePhotoUrl(), null, Instant.now());
        }

        return new MatchDto(null, other.getId(), other.getDisplayName(), other.getProfilePhotoUrl(), null, null);
    }

    private boolean createMatch(Long meId, Long targetUserId) {
        Instant now = Instant.now();
        boolean isNewMatch = !matchRepository.existsByUserAIdAndUserBIdAndType(meId, targetUserId, MatchType.MATCH) &&
                             !matchRepository.existsByUserAIdAndUserBIdAndType(targetUserId, meId, MatchType.MATCH);
        
        saveMatchIfNotExists(meId, targetUserId, now);
        saveMatchIfNotExists(targetUserId, meId, now);
        
        return isNewMatch;
    }

    private void saveMatchIfNotExists(Long userAId, Long userBId, Instant matchedAt) {
        if (!matchRepository.existsByUserAIdAndUserBIdAndType(userAId, userBId, MatchType.MATCH)) {
            matchRepository.save(MatchEntity.builder()
                    .userAId(userAId).userBId(userBId).type(MatchType.MATCH).matchedAt(matchedAt).build());
        }
    }

    @Override
    @Transactional
    public void pass(Long meId, Long targetUserId) {
        if (Objects.equals(meId, targetUserId)) return;
        if (!matchRepository.existsByUserAIdAndUserBIdAndType(meId, targetUserId, MatchType.PASS)) {
            matchRepository.save(MatchEntity.builder()
                    .userAId(meId).userBId(targetUserId).type(MatchType.PASS).build());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<MatchDto> myMatches(Long meId) {
        List<MatchEntity> matches = matchRepository.findByUserAIdOrUserBIdAndType(meId, meId, MatchType.MATCH);
        Set<Long> otherIds = matches.stream()
                .map(m -> Objects.equals(m.getUserAId(), meId) ? m.getUserBId() : m.getUserAId())
                .collect(Collectors.toSet());
        Map<Long, UserEntity> users = userRepository.findAllById(otherIds).stream()
                .collect(Collectors.toMap(UserEntity::getId, u -> u));

        Map<Long, MatchEntity> uniqueMatches = new java.util.HashMap<>();
        for (MatchEntity m : matches) {
            Long otherId = Objects.equals(m.getUserAId(), meId) ? m.getUserBId() : m.getUserAId();
            uniqueMatches.put(otherId, m);
        }

        return uniqueMatches.values().stream().map(m -> {
            Long otherId = Objects.equals(m.getUserAId(), meId) ? m.getUserBId() : m.getUserAId();
            UserEntity other = users.get(otherId);
            return new MatchDto(m.getId(), otherId, other != null ? other.getDisplayName() : "Unknown", other != null ? other.getProfilePhotoUrl() : null, null, m.getMatchedAt());
        }).toList();
    }

    @Override
    @Transactional
    public void unmatch(Long meId, Long targetUserId) {
        if (Objects.equals(meId, targetUserId)) {
            throw new IllegalArgumentException("Cannot unmatch yourself");
        }
        matchRepository.deleteByUserAIdAndUserBIdAndType(meId, targetUserId, MatchType.MATCH);
        matchRepository.deleteByUserAIdAndUserBIdAndType(targetUserId, meId, MatchType.MATCH);
        matchRepository.deleteByUserAIdAndUserBIdAndType(meId, targetUserId, MatchType.LIKE);
        matchRepository.deleteByUserAIdAndUserBIdAndType(targetUserId, meId, MatchType.LIKE);
    }

    private UserProfileDto toDto(UserEntity u) {
        return new UserProfileDto(u.getId(), u.getEmail(), u.getDisplayName(),
                u.getKnownLanguages(), u.getKnownLanguageProficiencies(), u.getLearningLanguages(),
                u.getAge(), u.getNationality(), u.getProfilePhotoUrl(), u.getBio());
    }

    private boolean matchesProficiencyRange(UserEntity user,
                                            ProficiencyLevel minLevel,
                                            ProficiencyLevel maxLevel) {
        if (minLevel == null && maxLevel == null) {
            return true;
        }
        Map<Language, ProficiencyLevel> profs = user.getKnownLanguageProficiencies();
        if (profs == null || profs.isEmpty()) {
            return false;
        }
        return profs.values().stream().anyMatch(level -> {
            if (minLevel != null && level.ordinal() < minLevel.ordinal()) {
                return false;
            }
            if (maxLevel != null && level.ordinal() > maxLevel.ordinal()) {
                return false;
            }
            return true;
        });
    }

    private Set<Language> toLangSet(List<String> ls) {
        if (ls == null || ls.isEmpty()) return Set.of();
        return ls.stream().map(String::trim).filter(s -> !s.isBlank())
                .map(String::toUpperCase).map(Language::valueOf).collect(Collectors.toSet());
    }

    private ProficiencyLevel parseLevel(String s) {
        if (s == null || s.isBlank()) return null;
        return ProficiencyLevel.valueOf(s.trim().toUpperCase());
    }
}
