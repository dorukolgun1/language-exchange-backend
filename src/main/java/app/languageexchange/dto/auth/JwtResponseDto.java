package app.languageexchange.dto.auth;

public record JwtResponseDto(
        String tokenType,
        String accessToken,
        long expiresAtEpochSeconds
) {
    public static JwtResponseDto bearer(String token, long exp) {
        return new JwtResponseDto("Bearer", token, exp);
    }
}
