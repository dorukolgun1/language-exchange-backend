package app.languageexchange.config;

import app.languageexchange.domain.enums.MatchType;
import app.languageexchange.metrics.DomainMetrics;
import app.languageexchange.repository.jpa.MatchRepository;
import app.languageexchange.repository.jpa.UserRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MetricsCollector {

    private final DomainMetrics domainMetrics;
    private final UserRepository userRepository;
    private final MatchRepository matchRepository;

    @PostConstruct
    public void init() {
        log.info("Initializing metrics collector...");
        collectMetrics();
    }

    @Scheduled(fixedRate = 30000) // Update every 30 seconds
    public void collectMetrics() {
        try {
            long totalUsers = userRepository.count();
            domainMetrics.setTotalUsers(totalUsers);

            long totalMatches = matchRepository.countByType(MatchType.MATCH) / 2;
            domainMetrics.setTotalMatches(totalMatches);

            long totalLikes = matchRepository.countByType(MatchType.LIKE);
            domainMetrics.setTotalLikes(totalLikes);

            log.info("Metrics updated - Users: {}, Matches: {}, Likes: {}", 
                    totalUsers, totalMatches, totalLikes);
        } catch (Exception e) {
            log.error("Error collecting metrics", e);
        }
    }
}

