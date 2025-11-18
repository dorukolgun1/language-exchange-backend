package app.languageexchange.service.mapping;

import app.languageexchange.dto.user.UpdateProfileRequestDto;
import app.languageexchange.dto.user.UserProfileDto;
import app.languageexchange.entity.UserEntity;
import org.springframework.stereotype.Component;

@Component
public class UserProfileMapper {
    public UserProfileDto toDto(UserEntity e) {
        return new UserProfileDto(
                e.getId(),
                e.getEmail(),
                e.getDisplayName(),
                e.getKnownLanguages(),
                e.getKnownLanguageProficiencies(),
                e.getLearningLanguages(),
                e.getAge(),
                e.getNationality(),
                e.getProfilePhotoUrl(),
                e.getBio()
        );
    }

    public void applyUpdate(UserEntity e, UpdateProfileRequestDto req) {
        if (req.displayName() != null) {
            e.setDisplayName(req.displayName());
        }
        if (req.knownLanguages() != null) {
            e.setKnownLanguages(req.knownLanguages());
        }
        if (req.knownLanguageProficiencies() != null) {
            e.setKnownLanguageProficiencies(req.knownLanguageProficiencies());
        }
        if (req.learningLanguages() != null) {
            e.setLearningLanguages(req.learningLanguages());
        }
        if (req.age() != null) {
            e.setAge(req.age());
        }
        if (req.nationality() != null) {
            e.setNationality(req.nationality());
        }
        if (req.profilePhotoUrl() != null) {
            e.setProfilePhotoUrl(req.profilePhotoUrl());
        }
        if (req.bio() != null) {
            e.setBio(req.bio());
        }
    }
}
