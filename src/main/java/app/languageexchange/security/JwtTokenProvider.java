package app.languageexchange.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Map;

@Component
public class JwtTokenProvider {
    private final SecretKey key;
    private final long expirationMinutes;

    public JwtTokenProvider(
            @Value("${app.security.jwt.secret}") String secret,
            @Value("${app.security.jwt.expiration-minutes}") long expirationMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMinutes = expirationMinutes;
    }

    public String createToken(Long userId, String email) {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(expirationMinutes * 60);
        return Jwts.builder()
                .subject(userId == null ? "" : String.valueOf(userId))
                .claims(Map.of("email", email))
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(key)
                .compact();
    }

    public String generateToken(String email) {
        return createToken(null, email);
    }


    public long getExpirationSeconds() {
        return expirationMinutes * 60;
    }

    public long getExpiresAtEpochSecondsFromNow() {
        return Instant.now().plusSeconds(expirationMinutes * 60).getEpochSecond();
    }

    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public Long getUserId(String token) {
        String sub = parse(token).getSubject();
        if (sub == null || sub.isBlank()) return null;
        try { 
            return Long.parseLong(sub); 
        } catch (NumberFormatException e) { 
            return null; 
        }
    }

    public String getEmail(String token) {
        return parse(token).get("email", String.class);
    }
}
