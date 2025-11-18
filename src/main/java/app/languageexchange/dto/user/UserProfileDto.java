package app.languageexchange.dto.user;

import app.languageexchange.domain.enums.Language;
import app.languageexchange.domain.enums.Nationality;
import app.languageexchange.domain.enums.ProficiencyLevel;

import java.util.Map;
import java.util.Set;

public record UserProfileDto(
        Long id,
        String email,
        String displayName,
        Set<Language> knownLanguages,
        Map<Language, ProficiencyLevel> knownLanguageProficiencies,
        Set<Language> learningLanguages,
        Integer age,
        Nationality nationality,
        String profilePhotoUrl,
        String bio
) {}

