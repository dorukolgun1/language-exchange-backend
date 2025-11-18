package app.languageexchange.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

@Component
public class DomainMetrics {

    private final Counter usersRegistered;

    private final Counter matchesCreated;

    private final Counter messagesSent;

    private final Counter likesProcessed;

    private final Counter discoveryRequests;

    private final Counter matchRequests;

    private final Counter chatRequests;

    private final Counter clientErrors;

    private final Counter serverErrors;

    private final Timer registerTimer;

    private final Timer matchTimer;

    private final MeterRegistry meterRegistry;

    private final Gauge usersTotalGauge;

    private final Gauge matchesTotalGauge;

    private final Gauge likesTotalGauge;

    private volatile long totalUsers = 0;

    private volatile long totalMatches = 0;

    private volatile long totalLikes = 0;

    public DomainMetrics(MeterRegistry registry) {
        this.meterRegistry = registry;
        
        this.usersRegistered = Counter.builder("users_registered_total")
                .description("Total number of registered users")
                .register(registry);

        this.matchesCreated = Counter.builder("matches_created_total")
                .description("Total number of mutual matches")
                .register(registry);

        this.messagesSent = Counter.builder("messages_sent_total")
                .description("Total number of messages sent")
                .register(registry);

        this.likesProcessed = Counter.builder("likes_processed_total")
                .description("Total number of like actions processed")
                .register(registry);

        this.registerTimer = Timer.builder("user_register_duration")
                .description("Time spent in user registration")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(registry);

        this.matchTimer = Timer.builder("match_creation_duration")
                .description("Time spent creating matches")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(registry);

        this.discoveryRequests = Counter.builder("api_discovery_requests_total")
                .description("Total discovery endpoint requests")
                .register(registry);

        this.matchRequests = Counter.builder("api_match_requests_total")
                .description("Total match endpoint requests")
                .register(registry);

        this.chatRequests = Counter.builder("api_chat_requests_total")
                .description("Total chat endpoint requests")
                .register(registry);

        this.clientErrors = Counter.builder("api_client_errors_total")
                .description("Total client errors (4xx)")
                .register(registry);

        this.serverErrors = Counter.builder("api_server_errors_total")
                .description("Total server errors (5xx)")
                .register(registry);

        this.usersTotalGauge = Gauge.builder("users_total", () -> totalUsers)
                .description("Total number of registered users in the database")
                .register(registry);
        
        this.matchesTotalGauge = Gauge.builder("matches_total", () -> totalMatches)
                .description("Total number of matches in the database")
                .register(registry);
        
        this.likesTotalGauge = Gauge.builder("likes_total", () -> totalLikes)
                .description("Total number of likes in the database")
                .register(registry);
    }

    public void setTotalUsers(long count) {
        this.totalUsers = count;
    }

    public void setTotalMatches(long count) {
        this.totalMatches = count;
    }

    public void setTotalLikes(long count) {
        this.totalLikes = count;
    }

    public void incUsersRegistered() {
        usersRegistered.increment();
    }

    public void incMatchesCreated() {
        matchesCreated.increment();
    }

    public void incMessagesSent() {
        messagesSent.increment();
    }

    public void incLikesProcessed() {
        likesProcessed.increment();
    }

    public <T> T timeRegister(java.util.function.Supplier<T> supplier) {
        return registerTimer.record(supplier::get);
    }

    public <T> T timeMatch(java.util.function.Supplier<T> supplier) {
        return matchTimer.record(supplier::get);
    }

    public void recordDiscoveryRequest() {
        discoveryRequests.increment();
    }

    public void recordMatchRequest() {
        matchRequests.increment();
    }

    public void recordChatRequest() {
        chatRequests.increment();
    }

    public void recordClientError(String path) {
        clientErrors.increment();
    }

    public void recordServerError(String path) {
        serverErrors.increment();
    }

    public void recordApiLatency(String path, long durationMs) {
        Timer timer = Timer.builder("api_request_duration_ms")
                .description("API request duration in milliseconds")
                .tag("path", sanitizePath(path)) // Tag with sanitized path
                .publishPercentiles(0.5, 0.75, 0.95, 0.99, 0.999) // Multiple percentiles
                .register(meterRegistry);
        
        timer.record(durationMs, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    private String sanitizePath(String path) {
        if (path.contains("/conversations/")) {
            return path.replaceAll("/\\d+", "/{id}");
        }
        return path;
    }
}
