package app.languageexchange.domain.service;

import app.languageexchange.dto.auth.JwtResponseDto;
import app.languageexchange.dto.auth.LoginRequestDto;
import app.languageexchange.dto.auth.RegisterRequestDto;
import app.languageexchange.dto.user.UserProfileDto;


public interface AuthService {
    JwtResponseDto login(LoginRequestDto req);
    UserProfileDto register(RegisterRequestDto req);
}
