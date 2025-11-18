package app.languageexchange.integration;

import app.languageexchange.entity.BlockEntity;
import app.languageexchange.entity.UserEntity;
import app.languageexchange.metrics.DomainMetrics;
import app.languageexchange.repository.jpa.BlockRepository;
import app.languageexchange.repository.jpa.UserRepository;
import app.languageexchange.security.JwtTokenProvider;
import app.languageexchange.config.WebSocketEventListener;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
class BlockControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BlockRepository blockRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @MockBean
    private WebSocketEventListener webSocketEventListener;

    @MockBean
    private DomainMetrics domainMetrics; // metrics not relevant for these flows

    private UserEntity blocker;
    private UserEntity blocked;

    @BeforeEach
    void setUp() {
        blockRepository.deleteAll();
        userRepository.deleteAll();

        blocker = userRepository.save(sampleUser("blocker@example.com", "Blocker"));
        blocked = userRepository.save(sampleUser("blocked@example.com", "Blocked"));
    }

    @Test
    void blockUser_WithValidToken_PersistsBlockRecord() throws Exception {
        mockMvc.perform(post("/api/v1/blocks")
                        .header(HttpHeaders.AUTHORIZATION, bearerFor(blocker))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("targetUserId", blocked.getId()))))
                .andExpect(status().isOk());

        assertThat(blockRepository.existsByBlockerIdAndBlockedId(blocker.getId(), blocked.getId())).isTrue();
    }

    @Test
    void unblockUser_RemovesExistingBlock() throws Exception {
        blockRepository.save(BlockEntity.builder()
                .blockerId(blocker.getId())
                .blockedId(blocked.getId())
                .createdAt(Instant.now())
                .build());

        mockMvc.perform(delete("/api/v1/blocks")
                        .header(HttpHeaders.AUTHORIZATION, bearerFor(blocker))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("targetUserId", blocked.getId()))))
                .andExpect(status().isOk());

        assertThat(blockRepository.existsByBlockerIdAndBlockedId(blocker.getId(), blocked.getId())).isFalse();
    }

    @Test
    void blockUser_WithoutAuthorization_Returns401() throws Exception {
        mockMvc.perform(post("/api/v1/blocks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("targetUserId", blocked.getId()))))
                .andExpect(status().isUnauthorized());

        assertThat(blockRepository.count()).isZero();
    }

    private UserEntity sampleUser(String email, String displayName) {
        return UserEntity.builder()
                .email(email)
                .displayName(displayName)
                .passwordHash(passwordEncoder.encode("Password123!"))
                .knownLanguages(Set.of(app.languageexchange.domain.enums.Language.ENGLISH))
                .knownLanguageProficiencies(Map.of(
                        app.languageexchange.domain.enums.Language.ENGLISH,
                        app.languageexchange.domain.enums.ProficiencyLevel.INTERMEDIATE))
                .learningLanguages(Set.of(app.languageexchange.domain.enums.Language.SPANISH))
                .age(27)
                .nationality(app.languageexchange.domain.enums.Nationality.TURKEY)
                .build();
    }

    private String bearerFor(UserEntity user) {
        return "Bearer " + jwtTokenProvider.createToken(user.getId(), user.getEmail());
    }
}


