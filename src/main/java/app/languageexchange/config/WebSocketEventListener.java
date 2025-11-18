package app.languageexchange.config;

import app.languageexchange.repository.jpa.UserRepository;
import app.languageexchange.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.time.Instant;

@Component
@RequiredArgsConstructor
@Slf4j
public class WebSocketEventListener {
    
    private final UserRepository userRepository;
    
    private final JwtTokenProvider jwtTokenProvider;

    @EventListener
    public void handleSessionConnected(SessionConnectedEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        String token = extractToken(headerAccessor);
        if (token != null) {
            try {
                Long userId = jwtTokenProvider.getUserId(token);
                if (userId != null) {
                    userRepository.findById(userId).ifPresent(user -> {
                        user.setIsOnline(true);
                        user.setLastSeen(Instant.now());
                        userRepository.save(user);
                    });
                }
            } catch (Exception e) {
                log.debug("Failed to update online status on connect", e);
            }
        }
    }

    @EventListener
    public void handleSessionDisconnect(SessionDisconnectEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        String token = extractToken(headerAccessor);
        if (token != null) {
            try {
                Long userId = jwtTokenProvider.getUserId(token);
                if (userId != null) {
                    userRepository.findById(userId).ifPresent(user -> {
                        user.setIsOnline(false);
                        user.setLastSeen(Instant.now());
                        userRepository.save(user);
                    });
                }
            } catch (Exception e) {
                log.debug("Failed to update online status on disconnect", e);
            }
        }
    }

    private String extractToken(StompHeaderAccessor headerAccessor) {
        if (headerAccessor.getNativeHeader("Authorization") != null) {
            String auth = headerAccessor.getNativeHeader("Authorization").get(0);
            if (auth != null && auth.startsWith("Bearer ")) {
                return auth.substring(7);
            }
        }
        return null;
    }
}

