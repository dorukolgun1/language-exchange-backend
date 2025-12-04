package app.languageexchange.service.impl;

import app.languageexchange.domain.enums.Nationality;
import app.languageexchange.domain.service.UserService;
import app.languageexchange.exception.ConflictException;
import app.languageexchange.dto.auth.RegisterRequestDto;
import app.languageexchange.dto.user.ProfileCompletionDto;
import app.languageexchange.dto.user.UpdateProfileRequestDto;
import app.languageexchange.dto.user.UserProfileDto;
import app.languageexchange.entity.UserEntity;
import app.languageexchange.repository.jpa.UserRepository;
import app.languageexchange.service.mapping.UserProfileMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserProfileMapper mapper;

    @Override
    public UserProfileDto register(RegisterRequestDto req) {
        userRepository.findByEmail(req.email()).ifPresent(u -> {
            throw new ConflictException("Email already in use");
        });
        var entity = UserEntity.builder()
                .email(req.email())
                .displayName(req.displayName())
                .passwordHash(passwordEncoder.encode(req.password()))
                .knownLanguages(req.knownLanguages())
                .learningLanguages(req.learningLanguages())
                .knownLanguageProficiencies(
                        req.knownLanguageProficiencies() != null ? req.knownLanguageProficiencies() : java.util.Map.of())
                .age(req.age() != null ? req.age() : 18)
                .nationality(req.nationality() != null ? req.nationality() : Nationality.OTHER)
                .profilePhotoUrl("")
                .build();

        return mapper.toDto(userRepository.save(entity));
    }

    @Override
    public UserProfileDto getById(Long id) {
        var e = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return mapper.toDto(e);
    }

    @Override
    public UserProfileDto update(Long id, UpdateProfileRequestDto req) {
        var e = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        mapper.applyUpdate(e, req);
        return mapper.toDto(userRepository.save(e));
    }


    @Override
    public ProfileCompletionDto getCompletionStatus(Long id) {
        var e = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        
        List<String> missing = new ArrayList<>();
        int totalFields = 6;
        int completedFields = 0;

        if (e.getProfilePhotoUrl() != null && !e.getProfilePhotoUrl().isBlank()) {
            completedFields++;
        } else {
            missing.add("profilePhoto");
        }
        if (e.getKnownLanguages() != null && !e.getKnownLanguages().isEmpty()) {
            completedFields++;
        } else {
            missing.add("knownLanguages");
        }
        if (e.getLearningLanguages() != null && !e.getLearningLanguages().isEmpty()) {
            completedFields++;
        } else {
            missing.add("learningLanguages");
        }
        if (e.getAge() != null) {
            completedFields++;
        } else {
            missing.add("age");
        }
        if (e.getNationality() != null) {
            completedFields++;
        } else {
            missing.add("nationality");
        }
        if (e.getKnownLanguageProficiencies() != null && 
            !e.getKnownLanguageProficiencies().isEmpty()) {
            completedFields++;
        } else {
            missing.add("knownLanguageProficiencies");
        }

        int percentage = (completedFields * 100) / totalFields;
        boolean isComplete = missing.isEmpty();
        String missingFields = String.join(", ", missing);
        return new ProfileCompletionDto(isComplete, percentage, missingFields);
    }
}
