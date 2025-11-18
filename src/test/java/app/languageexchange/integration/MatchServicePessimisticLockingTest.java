package app.languageexchange.integration;

import app.languageexchange.domain.enums.Language;
import app.languageexchange.domain.enums.MatchType;
import app.languageexchange.domain.enums.Nationality;
import app.languageexchange.domain.enums.ProficiencyLevel;
import app.languageexchange.domain.service.MatchService;
import app.languageexchange.entity.MatchEntity;
import app.languageexchange.entity.UserEntity;
import app.languageexchange.metrics.DomainMetrics;
import app.languageexchange.repository.jpa.ConversationRepository;
import app.languageexchange.repository.jpa.MatchRepository;
import app.languageexchange.repository.jpa.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.crypto.password.PasswordEncoderFactories.createDelegatingPasswordEncoder;

/**
 * Integration test for pessimistic locking in match service.
 * Tests concurrent like operations to ensure no duplicate matches are created.
 */
@SpringBootTest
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
class MatchServicePessimisticLockingTest {

    @Autowired
    private MatchService matchService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private ConversationRepository conversationRepository;

    @MockBean
    private DomainMetrics domainMetrics;

    private UserEntity user1;
    private UserEntity user2;
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        conversationRepository.deleteAll();
        matchRepository.deleteAll();
        userRepository.deleteAll();

        passwordEncoder = createDelegatingPasswordEncoder();

        user1 = userRepository.save(createUser("user1@test.com", "User 1"));
        user2 = userRepository.save(createUser("user2@test.com", "User 2"));
    }

    @Test
    void like_ConcurrentMutualLikes_CreatesOnlyOneMatch() throws Exception {
        int threadCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger errorCount = new AtomicInteger(0);
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {
            final int threadNum = i;
            Future<?> future = executor.submit(() -> {
                try {
                    latch.countDown();
                    latch.await();
                    
                    if (threadNum % 2 == 0) {
                        matchService.like(user1.getId(), user2.getId());
                    } else {
                        matchService.like(user2.getId(), user1.getId());
                    }
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    errorCount.incrementAndGet();
                    e.printStackTrace();
                }
            });
            futures.add(future);
        }

        for (Future<?> future : futures) {
            future.get();
        }

        executor.shutdown();

        long matchCount = matchRepository.findAll().stream()
                .filter(m -> m.getType() == MatchType.MATCH)
                .count();

        long likeCount = matchRepository.findAll().stream()
                .filter(m -> m.getType() == MatchType.LIKE)
                .count();

        System.out.println("Success count: " + successCount.get());
        System.out.println("Error count: " + errorCount.get());
        System.out.println("Total match records: " + matchCount);
        System.out.println("Total like records: " + likeCount);

        assertThat(successCount.get()).isEqualTo(threadCount);
        assertThat(matchCount).isEqualTo(2);
        assertThat(likeCount).isGreaterThanOrEqualTo(2);
        
        boolean match1Exists = matchRepository.existsByUserAIdAndUserBIdAndType(
                user1.getId(), user2.getId(), MatchType.MATCH);
        boolean match2Exists = matchRepository.existsByUserAIdAndUserBIdAndType(
                user2.getId(), user1.getId(), MatchType.MATCH);
        
        assertThat(match1Exists).isTrue();
        assertThat(match2Exists).isTrue();
    }

    @Test
    void like_ConcurrentSameUserLikes_NoDuplicateLikes() throws Exception {
        int threadCount = 20;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {
            Future<?> future = executor.submit(() -> {
                try {
                    latch.countDown();
                    latch.await();
                    matchService.like(user1.getId(), user2.getId());
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
            futures.add(future);
        }

        for (Future<?> future : futures) {
            future.get();
        }

        executor.shutdown();

        long likeCount = matchRepository.findAll().stream()
                .filter(m -> m.getType() == MatchType.LIKE &&
                        ((m.getUserAId().equals(user1.getId()) && m.getUserBId().equals(user2.getId())) ||
                         (m.getUserAId().equals(user2.getId()) && m.getUserBId().equals(user1.getId()))))
                .count();

        System.out.println("Success count: " + successCount.get());
        System.out.println("Total like records: " + likeCount);

        assertThat(successCount.get()).isEqualTo(threadCount);
        assertThat(likeCount).isLessThanOrEqualTo(2);
    }

    private UserEntity createUser(String email, String displayName) {
        return UserEntity.builder()
                .email(email)
                .displayName(displayName)
                .passwordHash(passwordEncoder.encode("Password123!"))
                .knownLanguages(Set.of(Language.ENGLISH))
                .knownLanguageProficiencies(Map.of(Language.ENGLISH, ProficiencyLevel.INTERMEDIATE))
                .learningLanguages(Set.of(Language.TURKISH))
                .age(25)
                .nationality(Nationality.TURKEY)
                .build();
    }
}


