package app.languageexchange.dto.request;

import app.languageexchange.domain.enums.ReportCategory;
import jakarta.validation.constraints.NotNull;

public record ReportUserRequestDto(
        @NotNull Long targetUserId,
        @NotNull ReportCategory category,
        String reason
) {}

