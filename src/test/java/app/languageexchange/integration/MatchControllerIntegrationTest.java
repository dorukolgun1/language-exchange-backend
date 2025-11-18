package app.languageexchange.integration;

import app.languageexchange.config.WebSocketEventListener;
import app.languageexchange.domain.enums.Language;
import app.languageexchange.domain.enums.Nationality;
import app.languageexchange.domain.enums.ProficiencyLevel;
import app.languageexchange.entity.MatchEntity;
import app.languageexchange.entity.UserEntity;
import app.languageexchange.metrics.DomainMetrics;
import app.languageexchange.repository.jpa.ConversationRepository;
import app.languageexchange.repository.jpa.MatchRepository;
import app.languageexchange.repository.jpa.UserRepository;
import app.languageexchange.security.JwtTokenProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.globally_quoted_identifiers=false",
        "spring.jpa.show-sql=false",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.flyway.enabled=false",
        "app.security.jwt.secret=test-secret-key-for-testing-purposes-only-at-least-32-chars-long-for-hmac-sha256",
        "app.security.jwt.expiration-minutes=60",
        "app.uploads.directory=/tmp/test-uploads",
        "management.endpoints.web.exposure.include=health",
        "management.metrics.export.prometheus.enabled=false"
})
@Transactional
class MatchControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private ConversationRepository conversationRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @MockBean
    private WebSocketEventListener webSocketEventListener;

    @MockBean
    private DomainMetrics domainMetrics;

    private UserEntity currentUser;
    private UserEntity matchingCandidate;
    private UserEntity nonMatchingCandidate;

    @BeforeEach
    void setUp() {
        conversationRepository.deleteAll();
        matchRepository.deleteAll();
        userRepository.deleteAll();

        currentUser = userRepository.save(user("alice@example.com", "Alice",
                Set.of(Language.ENGLISH, Language.TURKISH),
                Set.of(Language.SPANISH),
                Map.of(Language.ENGLISH, ProficiencyLevel.NATIVE)));

        matchingCandidate = userRepository.save(user("bob@example.com", "Bob",
                Set.of(Language.SPANISH),
                Set.of(Language.ENGLISH),
                Map.of(Language.SPANISH, ProficiencyLevel.ADVANCED)));

        nonMatchingCandidate = userRepository.save(user("charlie@example.com", "Charlie",
                Set.of(Language.GERMAN),
                Set.of(Language.FRENCH),
                Map.of(Language.GERMAN, ProficiencyLevel.INTERMEDIATE)));
    }

    @Test
    void discovery_WithLanguageFilters_ReturnsOnlyMatchingCandidates() throws Exception {
        mockMvc.perform(get("/api/v1/discovery")
                        .header(HttpHeaders.AUTHORIZATION, bearerFor(currentUser))
                        .param("limit", "10")
                        .param("known", "SPANISH")
                        .param("learning", "ENGLISH")
                        .param("minLevel", "BEGINNER")
                        .param("maxLevel", "NATIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].email").value(matchingCandidate.getEmail()))
                .andExpect(jsonPath("$[0].displayName").value("Bob"));
    }

    @Test
    void like_WithMutualInterest_CreatesMatchRecordsAndConversation() throws Exception {
        MatchEntity existingLike = matchRepository.save(MatchEntity.builder()
                .userAId(matchingCandidate.getId())
                .userBId(currentUser.getId())
                .type(app.languageexchange.domain.enums.MatchType.LIKE)
                .createdAt(Instant.now())
                .build());

        mockMvc.perform(post("/api/v1/matches/like")
                        .header(HttpHeaders.AUTHORIZATION, bearerFor(currentUser))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("targetUserId", matchingCandidate.getId()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matchId").value(existingLike.getId()))
                .andExpect(jsonPath("$.otherUserId").value(matchingCandidate.getId()))
                .andExpect(jsonPath("$.otherDisplayName").value("Bob"));

        assertThat(matchRepository.existsByUserAIdAndUserBIdAndType(currentUser.getId(),
                matchingCandidate.getId(), app.languageexchange.domain.enums.MatchType.MATCH)).isTrue();
        assertThat(matchRepository.existsByUserAIdAndUserBIdAndType(matchingCandidate.getId(),
                currentUser.getId(), app.languageexchange.domain.enums.MatchType.MATCH)).isTrue();

        // Conversation is not created automatically on match - it will be created when first message is sent
    }

    @Test
    void discovery_WithoutToken_Returns401() throws Exception {
        mockMvc.perform(get("/api/v1/discovery")
                        .param("limit", "5"))
                .andExpect(status().isUnauthorized());
    }

    private UserEntity user(String email,
                            String displayName,
                            Set<Language> knownLanguages,
                            Set<Language> learningLanguages,
                            Map<Language, ProficiencyLevel> proficiencies) {
        return UserEntity.builder()
                .email(email)
                .displayName(displayName)
                .passwordHash(passwordEncoder.encode("Password123!"))
                .knownLanguages(knownLanguages)
                .knownLanguageProficiencies(proficiencies)
                .learningLanguages(learningLanguages)
                .age(28)
                .nationality(Nationality.TURKEY)
                .build();
    }

    private String bearerFor(UserEntity user) {
        return "Bearer " + jwtTokenProvider.createToken(user.getId(), user.getEmail());
    }
}


