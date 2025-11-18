package app.languageexchange.service.impl;

import app.languageexchange.domain.service.AuthService;
import app.languageexchange.dto.auth.JwtResponseDto;
import app.languageexchange.dto.auth.LoginRequestDto;
import app.languageexchange.dto.auth.RegisterRequestDto;
import app.languageexchange.dto.user.UserProfileDto;
import app.languageexchange.entity.UserEntity;
import app.languageexchange.exception.ConflictException;
import app.languageexchange.repository.jpa.UserRepository;
import app.languageexchange.security.JwtTokenProvider;
import app.languageexchange.metrics.DomainMetrics;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import app.languageexchange.entity.RefreshTokenEntity;
import app.languageexchange.repository.jpa.RefreshTokenRepository;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwt;
    private final RefreshTokenRepository refreshTokenRepository;
    private final DomainMetrics domainMetrics;

    @Override
    public JwtResponseDto login(LoginRequestDto req) {
        UserEntity user = userRepository.findByEmail(req.email())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid credentials");
        }

        String access = jwt.createToken(user.getId(), user.getEmail());
        long exp = jwt.getExpiresAtEpochSecondsFromNow();
        issueRefreshToken(user.getId(), 30);
        return JwtResponseDto.bearer(access, exp);
    }

    @Override
    public UserProfileDto register(RegisterRequestDto req) {
        userRepository.findByEmail(req.email()).ifPresent(u -> {
            throw new ConflictException("Email already in use");
        });

        UserEntity user = UserEntity.builder()
                .email(req.email())
                .displayName(req.displayName())
                .passwordHash(passwordEncoder.encode(req.password()))
                .knownLanguages(req.knownLanguages())
                .learningLanguages(req.learningLanguages())
                .knownLanguageProficiencies(
                        req.knownLanguageProficiencies() != null ? req.knownLanguageProficiencies() : java.util.Map.of())
                .nationality(req.nationality())
                .age(req.age())
                .build();

        UserEntity saved = userRepository.save(user);
        domainMetrics.incUsersRegistered();
        return toDto(saved);
    }

    public JwtResponseDto refreshAccessToken(String refreshToken) {
        var rt = requireValidRefresh(refreshToken);
        var user = userRepository.findById(rt.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        String access = jwt.createToken(user.getId(), user.getEmail());
        long exp = jwt.getExpiresAtEpochSecondsFromNow();
        return JwtResponseDto.bearer(access, exp);
    }

    private static UserProfileDto toDto(UserEntity u) {
        return new UserProfileDto(
                u.getId(),
                u.getEmail(),
                u.getDisplayName(),
                u.getKnownLanguages(),
                u.getKnownLanguageProficiencies(),
                u.getLearningLanguages(),
                u.getAge(),
                u.getNationality(),
                u.getProfilePhotoUrl(),
                u.getBio()
        );
    }

    private String issueRefreshToken(Long userId, long daysValid) {
        var rt = RefreshTokenEntity.builder()
                .userId(userId)
                .token(UUID.randomUUID().toString())
                .expiresAt(Instant.now().plusSeconds(daysValid * 24 * 3600))
                .revoked(false)
                .build();
        refreshTokenRepository.save(rt);
        return rt.getToken();
    }

    private RefreshTokenEntity requireValidRefresh(String token) {
        var rt = refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));
        if (rt.isRevoked() || rt.getExpiresAt().isBefore(Instant.now())) {
            throw new IllegalArgumentException("Refresh token expired or revoked");
        }
        return rt;
    }
}
