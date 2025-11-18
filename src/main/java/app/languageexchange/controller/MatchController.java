package app.languageexchange.controller;

import app.languageexchange.domain.service.MatchService;
import app.languageexchange.dto.match.MatchDto;
import app.languageexchange.dto.user.UserProfileDto;
import app.languageexchange.security.JwtTokenProvider;
import io.jsonwebtoken.Claims;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
@Tag(name = "Matches", description = "API for discovering users and managing matches")
@SecurityRequirement(name = "bearerAuth")
public class MatchController {

    private final MatchService matchService;
    
    private final JwtTokenProvider jwt;

    @Operation(summary = "Discover potential matches", 
               description = "Get a list of potential language exchange partners based on preferences and filters")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "List of potential matches"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @GetMapping("/discovery")
    public List<UserProfileDto> discovery(
            @RequestHeader("Authorization") String auth,
            @Parameter(description = "Maximum number of results (default: 20)", example = "20")
            @RequestParam(defaultValue = "20") int limit,
            @Parameter(description = "Filter by languages user knows", example = "ENGLISH,TURKISH")
            @RequestParam(required = false) List<String> known,
            @Parameter(description = "Filter by languages user is learning", example = "SPANISH")
            @RequestParam(required = false) List<String> learning,
            @Parameter(description = "Minimum proficiency level", example = "BEGINNER")
            @RequestParam(required = false) String minLevel,
            @Parameter(description = "Maximum proficiency level", example = "ADVANCED")
            @RequestParam(required = false) String maxLevel
    ) {
        Long meId = resolveUserId(auth);
        return matchService.discover(meId, limit, known, learning, minLevel, maxLevel);
    }

    @Operation(summary = "Like a user", 
               description = "Express interest in matching with another user. Returns a MatchDto if mutual like occurs.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Like processed successfully"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @PostMapping("/matches/like")
    public MatchDto like(@RequestHeader("Authorization") String auth,
                         @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Target user ID")
                         @RequestBody Map<String, Long> body) {
        Long meId = resolveUserId(auth);
        return matchService.like(meId, body.get("targetUserId"));
    }

    @Operation(summary = "Pass on a user", description = "Indicate you are not interested in matching")
    @ApiResponse(responseCode = "200", description = "Pass successful")
    @PostMapping("/matches/pass")
    public void pass(@RequestHeader("Authorization") String auth,
                     @RequestBody Map<String, Long> body) {
        Long meId = resolveUserId(auth);
        matchService.pass(meId, body.get("targetUserId"));
    }

    @Operation(summary = "Get my matches", 
               description = "Retrieve all mutual matches for the authenticated user")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "List of matches"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @GetMapping("/matches")
    public List<MatchDto> myMatches(@RequestHeader("Authorization") String auth) {
        Long meId = resolveUserId(auth);
        return matchService.myMatches(meId);
    }

    @Operation(summary = "Unmatch with a user", 
               description = "Remove the match relationship with another user")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Unmatch successful"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @DeleteMapping("/matches")
    public void unmatch(@RequestHeader("Authorization") String auth,
                       @RequestBody Map<String, Long> body) {
        Long meId = resolveUserId(auth);
        matchService.unmatch(meId, body.get("targetUserId"));
    }

    private Long resolveUserId(String auth) {
        String token = auth.replace("Bearer ", "").trim();
        Claims claims = jwt.parse(token);
        String userIdStr = claims.getSubject();
        if (userIdStr == null || userIdStr.isBlank()) {
            throw new IllegalArgumentException("Invalid token");
        }
        try {
            return Long.parseLong(userIdStr);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid user ID in token");
        }
    }
}
