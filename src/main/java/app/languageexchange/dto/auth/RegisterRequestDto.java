package app.languageexchange.dto.auth;

import app.languageexchange.domain.enums.Language;
import app.languageexchange.domain.enums.Nationality;
import app.languageexchange.domain.enums.ProficiencyLevel;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;
import java.util.Set;


public record RegisterRequestDto(
        @NotBlank(message = "Email is required")
        @Email(message = "Email format is invalid")
        String email,
        
        @NotBlank(message = "Display name is required")
        @Size(min = 2, max = 50, message = "Display name must be between 2 and 50 characters")
        String displayName,
        
        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 100, message = "Password must be between 6 and 100 characters")
        String password,
        
        @NotNull(message = "Known languages are required")
        Set<Language> knownLanguages,
        

        @NotNull(message = "Learning languages are required")
        Set<Language> learningLanguages,

        Map<Language, ProficiencyLevel> knownLanguageProficiencies,
        
        Nationality nationality,
        
        Integer age
) {}

