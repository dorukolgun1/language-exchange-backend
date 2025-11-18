package app.languageexchange.integration;

import app.languageexchange.domain.enums.Language;
import app.languageexchange.domain.enums.Nationality;
import app.languageexchange.domain.enums.ProficiencyLevel;
import app.languageexchange.entity.ConversationEntity;
import app.languageexchange.entity.MessageEntity;
import app.languageexchange.entity.UserEntity;
import app.languageexchange.repository.jpa.ConversationRepository;
import app.languageexchange.repository.jpa.MessageRepository;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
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
class ChatControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ConversationRepository conversationRepository;

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @MockBean
    private WebSocketEventListener webSocketEventListener;

    private UserEntity user1;
    private UserEntity user2;
    private String user1Token;
    private String user2Token;

    @BeforeEach
    void setUp() throws Exception {
        userRepository.deleteAll();
        conversationRepository.deleteAll();
        messageRepository.deleteAll();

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

        // Get tokens
        user1Token = getToken("user1@example.com", "password123");
        user2Token = getToken("user2@example.com", "password123");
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
    void createConversation_WithValidParticipant_Returns200() throws Exception {
        String requestBody = String.format("""
                {
                    "participantId": %d
                }
                """, user2.getId());

        mockMvc.perform(post("/api/v1/conversations")
                        .header("Authorization", user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.participantId").value(user2.getId()))
                .andExpect(jsonPath("$.participantName").value("User Two"));
    }

    @Test
    void getConversations_WithToken_ReturnsList() throws Exception {
        // Create a conversation first
        ConversationEntity conversation = new ConversationEntity();
        conversation.setUserAId(user1.getId());
        conversation.setUserBId(user2.getId());
        conversation = conversationRepository.save(conversation);

        // Add a message to make it appear in list
        MessageEntity message = new MessageEntity();
        message.setConversationId(conversation.getId());
        message.setSenderId(user1.getId());
        message.setText("Hello");
        messageRepository.save(message);

        mockMvc.perform(get("/api/v1/conversations")
                        .header("Authorization", user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").value(conversation.getId()))
                .andExpect(jsonPath("$[0].participantId").value(user2.getId()));
    }

    @Test
    void getMessages_WithValidConversation_ReturnsMessages() throws Exception {
        // Create conversation
        ConversationEntity conversation = new ConversationEntity();
        conversation.setUserAId(user1.getId());
        conversation.setUserBId(user2.getId());
        conversation = conversationRepository.save(conversation);

        // Add messages
        MessageEntity message1 = new MessageEntity();
        message1.setConversationId(conversation.getId());
        message1.setSenderId(user1.getId());
        message1.setText("Hello");
        messageRepository.save(message1);

        MessageEntity message2 = new MessageEntity();
        message2.setConversationId(conversation.getId());
        message2.setSenderId(user2.getId());
        message2.setText("Hi there");
        messageRepository.save(message2);

        mockMvc.perform(get("/api/v1/conversations/" + conversation.getId() + "/messages")
                        .header("Authorization", user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].text").value("Hello"))
                .andExpect(jsonPath("$[1].text").value("Hi there"));
    }

    @Test
    void sendMessage_WithValidData_Returns200() throws Exception {
        // Create conversation
        ConversationEntity conversation = new ConversationEntity();
        conversation.setUserAId(user1.getId());
        conversation.setUserBId(user2.getId());
        conversation = conversationRepository.save(conversation);

        String requestBody = String.format("""
                {
                    "conversationId": %d,
                    "text": "Hello, how are you?"
                }
                """, conversation.getId());

        mockMvc.perform(post("/api/v1/messages")
                        .header("Authorization", user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.text").value("Hello, how are you?"))
                .andExpect(jsonPath("$.senderId").value(user1.getId()));
    }

}

