package app.languageexchange.domain.service;

import app.languageexchange.dto.auth.RegisterRequestDto;
import app.languageexchange.dto.user.ProfileCompletionDto;
import app.languageexchange.dto.user.UpdateProfileRequestDto;
import app.languageexchange.dto.user.UserProfileDto;

public interface UserService {
    
    UserProfileDto getById(Long id);
    
    UserProfileDto register(RegisterRequestDto req);
    
    UserProfileDto update(Long id, UpdateProfileRequestDto req);
    
    ProfileCompletionDto getCompletionStatus(Long id);
}