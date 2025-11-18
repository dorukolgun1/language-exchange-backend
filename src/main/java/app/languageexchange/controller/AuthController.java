package app.languageexchange.controller;

import app.languageexchange.dto.auth.JwtResponseDto;
import app.languageexchange.dto.auth.LoginRequestDto;
import app.languageexchange.dto.auth.RegisterRequestDto;
import app.languageexchange.dto.user.UserProfileDto;
import app.languageexchange.domain.service.AuthService;
import app.languageexchange.domain.service.UserService;
import app.languageexchange.security.JwtTokenProvider;
import app.languageexchange.domain.enums.Language;
import app.languageexchange.domain.enums.Nationality;
import app.languageexchange.domain.enums.ProficiencyLevel;
import io.jsonwebtoken.Claims;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "Authentication endpoints")
public class AuthController {
    private final AuthService authService;
    private final UserService userService;
    private final JwtTokenProvider jwt;

    @Operation(summary = "Register a new user", description = "Creates a new user account with the provided information")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "User successfully registered",
                    content = @Content(schema = @Schema(implementation = UserProfileDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid input data",
                    content = @Content(examples = @ExampleObject(value = "{\"error\": \"email Email is required\"}"))),
            @ApiResponse(responseCode = "409", description = "Email already in use",
                    content = @Content(examples = @ExampleObject(value = "{\"error\": \"Email already in use\"}")))
    })
    @PostMapping("/register")
    public ResponseEntity<UserProfileDto> register(@RequestBody Map<String, Object> req) {
        String email = (String) req.get("email");
        String name = (String) req.get("name");
        String displayName = (String) req.get("displayName");
        String password = (String) req.get("password");

        if (email == null || password == null) {
            return ResponseEntity.badRequest().build();
        }
        String finalDisplayName = name != null ? name : displayName;
        if (finalDisplayName == null) {
            return ResponseEntity.badRequest().build();
        }
        Integer age = null;
        if (req.containsKey("age")) {
            Object ageObj = req.get("age");
            if (ageObj instanceof Integer) {
                age = (Integer) ageObj;
            } else if (ageObj instanceof Number) {
                age = ((Number) ageObj).intValue();
            }
        }
        Nationality nationality = null;
        if (req.containsKey("nationality")) {
            String nationalityStr = (String) req.get("nationality");
            try {
                nationality = Nationality.valueOf(nationalityStr);
            } catch (IllegalArgumentException e) {

            }
        }
        Set<Language> knownLanguages = req.containsKey("knownLanguages")
                ? convertToLanguageSet(req.get("knownLanguages"))
                : Set.of();
        Set<Language> learningLanguages = req.containsKey("learningLanguages")
                ? convertToLanguageSet(req.get("learningLanguages"))
                : Set.of();
        Map<Language, ProficiencyLevel> proficiencyMap = req.containsKey("knownLanguageProficiencies")
                ? convertToProficiencyMap(req.get("knownLanguageProficiencies"))
                : Map.of();

        RegisterRequestDto registerReq = new RegisterRequestDto(
                email,
                finalDisplayName,
                password,
                knownLanguages,
                learningLanguages,
                proficiencyMap,
                nationality,
                age
        );
        
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(authService.register(registerReq));
    }

    @Operation(summary = "Login user", description = "Authenticates a user and returns a JWT token")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Login successful",
                    content = @Content(schema = @Schema(implementation = JwtResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "Invalid credentials",
                    content = @Content(examples = @ExampleObject(value = "{\"error\": \"Invalid credentials\"}")))
    })
    @PostMapping("/login")
    public ResponseEntity<JwtResponseDto> login(@Valid @RequestBody LoginRequestDto req) {
        return ResponseEntity.ok(authService.login(req));
    }

    @Operation(summary = "Get current user profile", description = "Retrieves the authenticated user's profile information from JWT token")
    @GetMapping("/me")
    public ResponseEntity<UserProfileDto> me(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        String raw = authorization.substring("Bearer ".length()).trim();

        Claims claims;
        try {
            claims = jwt.parse(raw);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String subject = claims.getSubject();
        if (subject == null || subject.isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Long userId;
        try {
            userId = Long.parseLong(subject);
        } catch (NumberFormatException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        return ResponseEntity.ok(userService.getById(userId));
    }

    @Operation(summary = "Refresh JWT token", description = "Generates a new access token using the refresh token from Authorization header")
    @PostMapping("/refresh")
    public ResponseEntity<JwtResponseDto> refresh(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        String raw = authorization.substring("Bearer ".length()).trim();

        Claims claims;
        try {
            claims = jwt.parse(raw);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Long userId = null;
        String subject = claims.getSubject();
        if (subject != null && !subject.isBlank()) {
            try {
                userId = Long.parseLong(subject);
            } catch (NumberFormatException ignored) {
            }
        }

        String email = claims.get("email", String.class);

        if (email == null && userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String newToken = jwt.createToken(userId, email);
        long exp = jwt.getExpiresAtEpochSecondsFromNow();
        return ResponseEntity.ok(JwtResponseDto.bearer(newToken, exp));
    }

    @Operation(summary = "Logout user", description = "Logs out the current user by invalidating refresh token cookie")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        ResponseCookie delete = ResponseCookie.from("refreshToken", "")
                .httpOnly(true).secure(false).path("/").maxAge(0).build();
        return ResponseEntity.noContent().header("Set-Cookie", delete.toString()).build();
    }

    private Set<Language> convertToLanguageSet(Object languagesObj) {
        if (languagesObj instanceof List) {
            return ((List<?>) languagesObj).stream()
                    .map(lang -> Language.valueOf(lang.toString()))
                    .collect(Collectors.toSet());
        }
        return Set.of();
    }

    @SuppressWarnings("unchecked")
    private Map<Language, ProficiencyLevel> convertToProficiencyMap(Object proficienciesObj) {
        try {
            if (proficienciesObj instanceof Map) {
                Map<?, ?> raw = (Map<?, ?>) proficienciesObj;
                return raw.entrySet().stream()
                        .filter(entry -> entry.getKey() != null && entry.getValue() != null)
                        .collect(Collectors.toMap(
                                entry -> Language.valueOf(entry.getKey().toString()),
                                entry -> ProficiencyLevel.valueOf(entry.getValue().toString())
                        ));
            }
            if (proficienciesObj instanceof List<?> list) {
                return list.stream()
                        .filter(item -> item instanceof Map)
                        .map(Map.class::cast)
                        .filter(map -> map.containsKey("language") && map.containsKey("proficiency"))
                        .collect(Collectors.toMap(
                                map -> Language.valueOf(map.get("language").toString()),
                                map -> ProficiencyLevel.valueOf(map.get("proficiency").toString())
                        ));
            }
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid knownLanguageProficiencies payload", e);
        }
        return Map.of();
    }
}
