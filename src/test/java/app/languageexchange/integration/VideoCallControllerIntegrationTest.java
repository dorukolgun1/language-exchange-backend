package app.languageexchange.integration;

import app.languageexchange.domain.enums.Language;
import app.languageexchange.domain.enums.Nationality;
import app.languageexchange.domain.enums.ProficiencyLevel;
import app.languageexchange.entity.ConversationEntity;
import app.languageexchange.entity.UserEntity;
import app.languageexchange.repository.jpa.ConversationRepository;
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
    "agora.app-id=test-app-id",
    "agora.app-certificate=test-certificate",
    "agora.token-expiration-seconds=3600",
    "app.uploads.directory=/tmp/test-uploads",
    "management.endpoints.web.exposure.include=health",
    "management.metrics.export.prometheus.enabled=false"
})
@Transactional
class VideoCallControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ConversationRepository conversationRepository;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @MockBean
    private WebSocketEventListener webSocketEventListener;

    private UserEntity user1;
    private UserEntity user2;
    private String user1Token;
    private ConversationEntity conversation;

    @BeforeEach
    void setUp() throws Exception {
        userRepository.deleteAll();
        conversationRepository.deleteAll();

        // Create user1
        user1 = UserEntity.builder()
                .email("user1@example.com")
                .passwordHash(passwordEncoder.encode("password123"))
                .displayName("User One")
                .knownLanguages(Set.of(Language.ENGLISH))
                .knownLanguageProficiencies(Map.of(Language.ENGLISH, ProficiencyLevel.INTERMEDIATE))
                .learningLanguages(Set.of(Language.SPANISH))
                .nationality(Nationality.TURKEY)
                .build();
        user1 = userRepository.save(user1);

        // Create user2
        user2 = UserEntity.builder()
                .email("user2@example.com")
                .passwordHash(passwordEncoder.encode("password123"))
                .displayName("User Two")
                .knownLanguages(Set.of(Language.SPANISH))
                .knownLanguageProficiencies(Map.of(Language.SPANISH, ProficiencyLevel.INTERMEDIATE))
                .learningLanguages(Set.of(Language.ENGLISH))
                .nationality(Nationality.USA)
                .build();
        user2 = userRepository.save(user2);

        // Create conversation
        conversation = new ConversationEntity();
        conversation.setUserAId(user1.getId());
        conversation.setUserBId(user2.getId());
        conversation = conversationRepository.save(conversation);

        // Get token
        user1Token = getToken("user1@example.com", "password123");
    }

    private String getToken(String email, String password) throws Exception {
        String requestBody = String.format("""
                {
                    "email": "%s",
                    "password": "%s"
                }
                """, email, password);

        String response = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return "Bearer " + objectMapper.readTree(response).get("accessToken").asText();
    }

    @Test
    void generateToken_WithValidData_Returns200() throws Exception {
        String requestBody = """
                {
                    "channelName": "test-channel",
                    "uid": 123
                }
                """;

        mockMvc.perform(post("/api/videocall/token")
                        .header("Authorization", user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.channelName").value("test-channel"))
                .andExpect(jsonPath("$.uid").value(123));
    }

    @Test
    void initiateCall_WithValidConversation_Returns200() throws Exception {
        String requestBody = String.format("""
                {
                    "recipientId": %d
                }
                """, user2.getId());

        mockMvc.perform(post("/api/videocall/initiate")
                        .header("Authorization", user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.channelName").exists());
    }

}

