package app.languageexchange.dto.user;

import app.languageexchange.domain.enums.Language;
import app.languageexchange.domain.enums.Nationality;
import app.languageexchange.domain.enums.ProficiencyLevel;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.util.Map;
import java.util.Set;

public record UpdateProfileRequestDto(
        @Size(min = 2, max = 50, message = "Display name must be between 2 and 50 characters")
        String displayName,
        
        Set<Language> knownLanguages,
        Map<Language, ProficiencyLevel> knownLanguageProficiencies,
        Set<Language> learningLanguages,
        
        @Min(value = 13, message = "Age must be at least 13")
        @Max(value = 120, message = "Age must be at most 120")
        Integer age,
        
        Nationality nationality,
        
        String profilePhotoUrl,
        
        @Size(max = 500, message = "Bio must be at most 500 characters")
        String bio
) {}
