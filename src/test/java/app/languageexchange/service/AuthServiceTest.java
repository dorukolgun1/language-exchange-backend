package app.languageexchange.service;

import app.languageexchange.metrics.DomainMetrics;
import app.languageexchange.repository.jpa.RefreshTokenRepository;
import app.languageexchange.domain.enums.Language;
import app.languageexchange.domain.enums.Nationality;
import app.languageexchange.domain.enums.ProficiencyLevel;
import app.languageexchange.dto.auth.LoginRequestDto;
import app.languageexchange.dto.auth.RegisterRequestDto;
import app.languageexchange.dto.user.UserProfileDto;
import app.languageexchange.exception.ConflictException;
import app.languageexchange.entity.UserEntity;
import app.languageexchange.entity.RefreshTokenEntity;
import app.languageexchange.repository.jpa.UserRepository;
import app.languageexchange.security.JwtTokenProvider;
import app.languageexchange.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private DomainMetrics domainMetrics;

    @InjectMocks
    private AuthServiceImpl authService;

    private RegisterRequestDto validRegisterRequest;
    private UserEntity existingUser;
    private UserEntity savedUser;

    @BeforeEach
    void setUp() {
        validRegisterRequest = new RegisterRequestDto(
                "test@example.com",
                "Test User",
                "password123",
                Set.of(Language.ENGLISH, Language.TURKISH),
                Set.of(Language.SPANISH, Language.FRENCH),
                Map.of(Language.ENGLISH, ProficiencyLevel.INTERMEDIATE),
                Nationality.TURKEY,
                25
        );

        existingUser = UserEntity.builder()
                .id(1L)
                .email("test@example.com")
                .passwordHash("hashedPassword")
                .displayName("Test User")
                .build();

        savedUser = UserEntity.builder()
                .id(1L)
                .email("test@example.com")
                .passwordHash("hashedPassword")
                .displayName("Test User")
                .knownLanguages(Set.of(Language.ENGLISH, Language.TURKISH))
                .learningLanguages(Set.of(Language.SPANISH, Language.FRENCH))
                .knownLanguageProficiencies(Map.of(Language.ENGLISH, ProficiencyLevel.INTERMEDIATE))
                .age(25)
                .nationality(Nationality.TURKEY)
                .build();
    }

    @Test
    void register_WithValidData_ReturnsUserProfile() {
        // Given
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("hashedPassword");
        when(userRepository.save(any(UserEntity.class))).thenReturn(savedUser);

        // When
        UserProfileDto result = authService.register(validRegisterRequest);

        // Then
        assertNotNull(result);
        assertEquals("test@example.com", result.email());
        assertEquals("Test User", result.displayName());
        assertEquals(Set.of(Language.ENGLISH, Language.TURKISH), result.knownLanguages());
        verify(userRepository).findByEmail("test@example.com");
        verify(userRepository).save(any(UserEntity.class));
        verify(passwordEncoder).encode("password123");
        verify(domainMetrics).incUsersRegistered();
    }

    @Test
    void register_WithExistingEmail_ThrowsConflictException() {
        // Given
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(existingUser));

        // When & Then
        assertThrows(ConflictException.class, () -> authService.register(validRegisterRequest));
        verify(userRepository).findByEmail("test@example.com");
        verify(userRepository, never()).save(any(UserEntity.class));
    }

    @Test
    void login_WithValidCredentials_ReturnsJwtResponse() {
        // Given
        LoginRequestDto loginRequest = new LoginRequestDto("test@example.com", "password123");
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(existingUser));
        when(passwordEncoder.matches("password123", "hashedPassword")).thenReturn(true);
        when(jwtTokenProvider.createToken(any(), anyString())).thenReturn("jwtToken");
        when(jwtTokenProvider.getExpiresAtEpochSecondsFromNow()).thenReturn(1234567890L);

        // When
        var result = authService.login(loginRequest);

        // Then
        assertNotNull(result);
        assertEquals("jwtToken", result.accessToken());
        assertEquals(1234567890L, result.expiresAtEpochSeconds());
        verify(userRepository).findByEmail("test@example.com");
        verify(passwordEncoder).matches("password123", "hashedPassword");
    }

    @Test
    void refreshAccessToken_WithValidToken_ReturnsJwtResponse() {
        // Given
        RefreshTokenEntity refreshToken = RefreshTokenEntity.builder()
                .userId(1L)
                .token("refresh-token")
                .expiresAt(Instant.now().plusSeconds(3600))
                .revoked(false)
                .build();

        when(refreshTokenRepository.findByToken("refresh-token")).thenReturn(Optional.of(refreshToken));
        when(userRepository.findById(1L)).thenReturn(Optional.of(existingUser));
        when(jwtTokenProvider.createToken(1L, "test@example.com")).thenReturn("new-jwt");
        when(jwtTokenProvider.getExpiresAtEpochSecondsFromNow()).thenReturn(987654321L);

        // When
        var result = authService.refreshAccessToken("refresh-token");

        // Then
        assertNotNull(result);
        assertEquals("new-jwt", result.accessToken());
        assertEquals(987654321L, result.expiresAtEpochSeconds());
        verify(refreshTokenRepository).findByToken("refresh-token");
        verify(userRepository).findById(1L);
        verify(jwtTokenProvider).createToken(1L, "test@example.com");
    }

    @Test
    void refreshAccessToken_WithUnknownToken_ThrowsException() {
        // Given
        when(refreshTokenRepository.findByToken("missing-token")).thenReturn(Optional.empty());

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> authService.refreshAccessToken("missing-token"));
        verify(refreshTokenRepository).findByToken("missing-token");
        verify(userRepository, never()).findById(anyLong());
    }

    @Test
    void refreshAccessToken_WithExpiredToken_ThrowsException() {
        // Given
        RefreshTokenEntity expiredToken = RefreshTokenEntity.builder()
                .userId(1L)
                .token("expired-token")
                .expiresAt(Instant.now().minusSeconds(60))
                .revoked(false)
                .build();

        when(refreshTokenRepository.findByToken("expired-token")).thenReturn(Optional.of(expiredToken));

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> authService.refreshAccessToken("expired-token"));
        verify(refreshTokenRepository).findByToken("expired-token");
        verify(userRepository, never()).findById(anyLong());
    }
}

