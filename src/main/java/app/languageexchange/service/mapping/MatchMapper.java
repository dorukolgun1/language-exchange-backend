package app.languageexchange.service.mapping;

import app.languageexchange.dto.match.MatchDto;
import app.languageexchange.entity.MatchEntity;

public class MatchMapper {
    public MatchDto toDto(MatchEntity m, String otherDisplayName, String otherProfilePhotoUrl) {
        return new MatchDto(m.getId(), null, otherDisplayName, otherProfilePhotoUrl, null, m.getMatchedAt());
    }
}

