package app.languageexchange.dto.match;

import java.time.Instant;

public record MatchDto(
        Long matchId,
        Long otherUserId,
        String otherDisplayName,
        String otherProfilePhotoUrl,
        String lastMessagePreview,
        Instant matchedAt
) {}