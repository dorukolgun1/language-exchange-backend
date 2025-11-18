package app.languageexchange.service;

import app.languageexchange.metrics.DomainMetrics;
import app.languageexchange.repository.jpa.ConversationRepository;
import app.languageexchange.domain.enums.Language;
import app.languageexchange.domain.enums.MatchType;
import app.languageexchange.domain.enums.Nationality;
import app.languageexchange.domain.enums.ProficiencyLevel;
import app.languageexchange.dto.match.MatchDto;
import app.languageexchange.dto.user.UserProfileDto;
import app.languageexchange.entity.MatchEntity;
import app.languageexchange.entity.UserEntity;
import app.languageexchange.repository.jpa.BlockRepository;
import app.languageexchange.repository.jpa.MatchRepository;
import app.languageexchange.repository.jpa.UserRepository;
import app.languageexchange.service.impl.MatchServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private MatchRepository matchRepository;

    @Mock
    private BlockRepository blockRepository;

    @Mock
    private ConversationRepository conversationRepository;

    @Mock
    private DomainMetrics domainMetrics;

    @InjectMocks
    private MatchServiceImpl matchService;

    private UserEntity currentUser;
    private UserEntity candidateUser;
    private MatchEntity existingLike;

    @BeforeEach
    void setUp() {
        currentUser = UserEntity.builder()
                .id(1L)
                .email("user1@example.com")
                .displayName("User 1")
                .knownLanguages(Set.of(Language.ENGLISH, Language.TURKISH))
                .knownLanguageProficiencies(Map.of(Language.ENGLISH, ProficiencyLevel.INTERMEDIATE))
                .learningLanguages(Set.of(Language.SPANISH))
                .age(25)
                .nationality(Nationality.TURKEY)
                .build();

        candidateUser = UserEntity.builder()
                .id(2L)
                .email("user2@example.com")
                .displayName("User 2")
                .knownLanguages(Set.of(Language.SPANISH))
                .knownLanguageProficiencies(Map.of(Language.SPANISH, ProficiencyLevel.ADVANCED))
                .learningLanguages(Set.of(Language.ENGLISH))
                .age(28)
                .nationality(Nationality.SPAIN)
                .build();

        existingLike = MatchEntity.builder()
                .id(100L)
                .userAId(2L)
                .userBId(1L)
                .type(MatchType.LIKE)
                .build();
    }

    @Test
    void discover_WithNoPreviousSwipes_ReturnsCandidates() {
        // Given
        when(userRepository.findById(1L)).thenReturn(Optional.of(currentUser));
        when(matchRepository.findAllSwipedTargets(1L)).thenReturn(Collections.emptyList());
        when(blockRepository.findBlockedUserIdsByBlockerId(1L)).thenReturn(Collections.emptyList());
        when(blockRepository.findBlockerIdsByBlockedId(1L)).thenReturn(Collections.emptyList());
        when(userRepository.findByIdNot(1L)).thenReturn(List.of(candidateUser));
        when(userRepository.findAllById(anyList())).thenReturn(List.of(candidateUser));

        // When
        List<UserProfileDto> result = matchService.discover(1L, 10, null, null, null, null);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("User 2", result.get(0).displayName());
        verify(userRepository).findById(1L);
        verify(matchRepository).findAllSwipedTargets(1L);
    }

    @Test
    void like_WithMutualLike_CreatesMatch() {
        // Given
        Long smallerId = Math.min(1L, 2L);
        Long largerId = Math.max(1L, 2L);
        
        when(userRepository.findById(2L)).thenReturn(Optional.of(candidateUser));
        when(matchRepository.findByUserAIdAndUserBIdAndTypeWithLock(smallerId, largerId, MatchType.LIKE))
                .thenReturn(Optional.empty());
        when(matchRepository.findByUserAIdAndUserBIdAndTypeWithLock(largerId, smallerId, MatchType.LIKE))
                .thenReturn(Optional.of(existingLike));
        when(matchRepository.existsByUserAIdAndUserBIdAndType(1L, 2L, MatchType.MATCH)).thenReturn(false);
        when(matchRepository.existsByUserAIdAndUserBIdAndType(2L, 1L, MatchType.MATCH)).thenReturn(false);

        // When
        MatchDto result = matchService.like(1L, 2L);

        // Then
        assertNotNull(result);
        assertEquals(2L, result.otherUserId());
        assertEquals("User 2", result.otherDisplayName());
        assertNotNull(result.matchId());
        // My like (1) + two match records (2) = 3 saves total
        verify(matchRepository, times(3)).save(any(MatchEntity.class));
        verify(domainMetrics).incMatchesCreated();
    }

    @Test
    void like_WithNoMutualLike_ReturnsNullMatchId() {
        // Given
        Long smallerId = Math.min(1L, 2L);
        Long largerId = Math.max(1L, 2L);
        
        when(userRepository.findById(2L)).thenReturn(Optional.of(candidateUser));
        when(matchRepository.findByUserAIdAndUserBIdAndTypeWithLock(smallerId, largerId, MatchType.LIKE))
                .thenReturn(Optional.empty());
        when(matchRepository.findByUserAIdAndUserBIdAndTypeWithLock(largerId, smallerId, MatchType.LIKE))
                .thenReturn(Optional.empty());

        // When
        MatchDto result = matchService.like(1L, 2L);

        // Then
        assertNotNull(result);
        assertEquals(2L, result.otherUserId());
        assertNull(result.matchId());
        verify(matchRepository).save(any(MatchEntity.class)); // Only my like
        verify(matchRepository, times(1)).save(any(MatchEntity.class)); // No match creation
    }

    @Test
    void pass_CreatesPassEntity() {
        // Given
        when(matchRepository.existsByUserAIdAndUserBIdAndType(1L, 2L, MatchType.PASS)).thenReturn(false);

        // When
        matchService.pass(1L, 2L);

        // Then
        verify(matchRepository).existsByUserAIdAndUserBIdAndType(1L, 2L, MatchType.PASS);
        verify(matchRepository).save(any(MatchEntity.class));
    }

    @Test
    void discover_WithLanguageAndProficiencyFilters_ReturnsOnlyMatchingCandidates() {
        // Given
        when(userRepository.findById(1L)).thenReturn(Optional.of(currentUser));
        when(matchRepository.findAllSwipedTargets(1L)).thenReturn(Collections.emptyList());
        when(blockRepository.findBlockedUserIdsByBlockerId(1L)).thenReturn(Collections.emptyList());
        when(blockRepository.findBlockerIdsByBlockedId(1L)).thenReturn(Collections.emptyList());

        UserEntity matchingCandidate = UserEntity.builder()
                .id(3L)
                .email("match@example.com")
                .displayName("Match Candidate")
                .knownLanguages(Set.of(Language.ENGLISH, Language.SPANISH))
                .knownLanguageProficiencies(Map.of(
                        Language.ENGLISH, ProficiencyLevel.NATIVE,
                        Language.SPANISH, ProficiencyLevel.ADVANCED))
                .learningLanguages(Set.of(Language.TURKISH))
                .build();

        UserEntity nonMatchingCandidate = UserEntity.builder()
                .id(4L)
                .email("nonmatch@example.com")
                .displayName("Non Match")
                .knownLanguages(Set.of(Language.FRENCH))
                .knownLanguageProficiencies(Map.of(Language.FRENCH, ProficiencyLevel.BEGINNER))
                .learningLanguages(Set.of(Language.GERMAN))
                .build();

        when(userRepository.findByIdNot(1L)).thenReturn(List.of(matchingCandidate, nonMatchingCandidate));
        when(userRepository.findAllById(anyList())).thenReturn(List.of(matchingCandidate, nonMatchingCandidate));

        // When
        List<UserProfileDto> result = matchService.discover(
                1L,
                10,
                List.of(Language.ENGLISH.name()),
                List.of(Language.TURKISH.name()),
                ProficiencyLevel.INTERMEDIATE.name(),
                ProficiencyLevel.NATIVE.name()
        );

        // Then
        assertEquals(1, result.size());
        assertEquals("Match Candidate", result.get(0).displayName());
        verify(userRepository).findById(1L);
        verify(userRepository).findByIdNot(1L);
    }

    @Test
    void myMatches_WithExistingMatches_ReturnsDtos() {
        MatchEntity matchAsUserA = MatchEntity.builder()
                .id(200L)
                .userAId(1L)
                .userBId(2L)
                .type(MatchType.MATCH)
                .matchedAt(Instant.parse("2023-01-01T10:15:30Z"))
                .build();

        MatchEntity matchAsUserB = MatchEntity.builder()
                .id(201L)
                .userAId(3L)
                .userBId(1L)
                .type(MatchType.MATCH)
                .matchedAt(Instant.parse("2023-02-01T10:15:30Z"))
                .build();

        UserEntity thirdUser = UserEntity.builder()
                .id(3L)
                .displayName("User 3")
                .build();

        when(matchRepository.findByUserAIdOrUserBIdAndType(1L, 1L, MatchType.MATCH))
                .thenReturn(List.of(matchAsUserA, matchAsUserB));
        when(userRepository.findAllById(any()))
                .thenReturn(List.of(candidateUser, thirdUser));

        List<MatchDto> result = matchService.myMatches(1L);

        assertEquals(2, result.size());
        assertTrue(result.stream().anyMatch(dto -> dto.otherUserId().equals(2L) && "User 2".equals(dto.otherDisplayName())));
        assertTrue(result.stream().anyMatch(dto -> dto.otherUserId().equals(3L) && "User 3".equals(dto.otherDisplayName())));
        verify(matchRepository).findByUserAIdOrUserBIdAndType(1L, 1L, MatchType.MATCH);
        verify(userRepository).findAllById(any());
    }

    @Test
    void unmatch_RemovesMatchAndLikeRelationships() {
        matchService.unmatch(1L, 2L);

        verify(matchRepository).deleteByUserAIdAndUserBIdAndType(1L, 2L, MatchType.MATCH);
        verify(matchRepository).deleteByUserAIdAndUserBIdAndType(2L, 1L, MatchType.MATCH);
        verify(matchRepository).deleteByUserAIdAndUserBIdAndType(1L, 2L, MatchType.LIKE);
        verify(matchRepository).deleteByUserAIdAndUserBIdAndType(2L, 1L, MatchType.LIKE);
    }

}

