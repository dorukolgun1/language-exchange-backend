package app.languageexchange.controller;

import app.languageexchange.dto.user.ProfileCompletionDto;
import app.languageexchange.dto.user.UpdateProfileRequestDto;
import app.languageexchange.dto.user.UserProfileDto;
import app.languageexchange.domain.service.UserService;
import app.languageexchange.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "User", description = "User profile management endpoints")
public class UserController {
    
    private final UserService userService;

    @Operation(summary = "Get profile completion status", description = "Returns profile completion percentage and missing fields for current user")
    @GetMapping("/me/completion")
    public ResponseEntity<ProfileCompletionDto> getCompletion() {
        Long userId = AuthUser.id();
        if (userId == null) {
            return ResponseEntity.status(401).build();
        }
        return ResponseEntity.ok(userService.getCompletionStatus(userId));
    }

    @Operation(summary = "Get user profile by ID", description = "Retrieves public profile information for a specific user")
    @GetMapping("/{id}")
    public ResponseEntity<UserProfileDto> get(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getById(id));
    }

    @Operation(summary = "Update user profile", description = "Updates profile information such as display name, languages, proficiencies, bio, age, and nationality")
    @PutMapping("/{id}")
    public ResponseEntity<UserProfileDto> update(@PathVariable Long id,
                                                  @Valid @RequestBody UpdateProfileRequestDto req) {
        return ResponseEntity.ok(userService.update(id, req));
    }
}
