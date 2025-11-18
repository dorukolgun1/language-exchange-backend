package app.languageexchange.domain.service;

import app.languageexchange.dto.match.MatchDto;
import app.languageexchange.dto.user.UserProfileDto;

import java.util.List;

public interface MatchService {

    List<UserProfileDto> discover(
            Long meId,
            int limit,
            List<String> known,
            List<String> learning,
            String minLevel,
            String maxLevel
    );

    MatchDto like(Long meId, Long targetUserId);

    void pass(Long meId, Long targetUserId);

    List<MatchDto> myMatches(Long meId);

    void unmatch(Long meId, Long targetUserId);
}
