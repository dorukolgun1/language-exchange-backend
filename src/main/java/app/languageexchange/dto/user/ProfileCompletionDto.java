package app.languageexchange.dto.user;

public record ProfileCompletionDto(
        boolean isComplete,
        int completionPercentage,
        String missingFields
) {}

