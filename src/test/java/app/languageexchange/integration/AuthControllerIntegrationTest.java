package app.languageexchange.integration;

import app.languageexchange.domain.enums.Language;
import app.languageexchange.domain.enums.Nationality;
import app.languageexchange.domain.enums.ProficiencyLevel;
import app.languageexchange.entity.UserEntity;
import app.languageexchange.repository.jpa.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import app.languageexchange.config.WebSocketEventListener;

import java.util.Map;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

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
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @MockBean
    private WebSocketEventListener webSocketEventListener;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }

    @Test
    void register_WithValidData_Returns201() throws Exception {
        String requestBody = """
                {
                    "email": "test@example.com",
                    "password": "password123",
                    "displayName": "Test User",
                    "knownLanguages": ["ENGLISH", "TURKISH"],
                    "learningLanguages": ["SPANISH", "FRENCH"],
                    "knownLanguageProficiencies": {
                        "ENGLISH": "ADVANCED",
                        "TURKISH": "INTERMEDIATE"
                    },
                    "age": 25,
                    "nationality": "TURKEY"
                }
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("test@example.com"))
                .andExpect(jsonPath("$.displayName").value("Test User"))
                .andExpect(jsonPath("$.knownLanguages").isArray());
    }

    @Test
    void register_WithDuplicateEmail_Returns409() throws Exception {
        // Create existing user
        UserEntity existingUser = UserEntity.builder()
                .email("existing@example.com")
                .passwordHash("hashed")
                .displayName("Existing")
                .knownLanguages(Set.of(Language.ENGLISH))
                .knownLanguageProficiencies(Map.of(Language.ENGLISH, ProficiencyLevel.INTERMEDIATE))
                .learningLanguages(Set.of(Language.SPANISH))
                .nationality(Nationality.TURKEY)
                .build();
        userRepository.save(existingUser);

        String requestBody = """
                {
                    "email": "existing@example.com",
                    "password": "password123",
                    "displayName": "New User",
                    "knownLanguages": ["ENGLISH"],
                    "learningLanguages": ["SPANISH"],
                    "knownLanguageProficiencies": {
                        "ENGLISH": "INTERMEDIATE"
                    },
                    "age": 25,
                    "nationality": "TURKEY"
                }
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Email already in use"));
    }

    @Test
    void login_WithValidCredentials_Returns200() throws Exception {
        // Create user first with properly encoded password
        UserEntity user = UserEntity.builder()
                .email("login@example.com")
                .passwordHash(passwordEncoder.encode("password123")) // Properly encode password
                .displayName("Login User")
                .knownLanguages(Set.of(Language.ENGLISH))
                .knownLanguageProficiencies(Map.of(Language.ENGLISH, ProficiencyLevel.INTERMEDIATE))
                .learningLanguages(Set.of(Language.SPANISH))
                .nationality(Nationality.TURKEY)
                .build();
        userRepository.save(user);

        String requestBody = """
                {
                    "email": "login@example.com",
                    "password": "password123"
                }
                """;

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists())
                .andExpect(jsonPath("$.expiresAtEpochSeconds").exists());
    }

    @Test
    void login_WithInvalidCredentials_Returns401() throws Exception {
        String requestBody = """
                {
                    "email": "nonexistent@example.com",
                    "password": "wrongpassword"
                }
                """;

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").exists());
    }
}

