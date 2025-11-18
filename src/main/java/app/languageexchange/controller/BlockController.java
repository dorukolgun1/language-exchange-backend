package app.languageexchange.controller;

import app.languageexchange.domain.service.BlockService;
import app.languageexchange.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/blocks")
@RequiredArgsConstructor
@Tag(name = "Block", description = "User blocking endpoints")
public class BlockController {

    private final BlockService blockService;

    @Operation(summary = "Block a user", description = "Blocks a user to prevent them from appearing in discovery, sending messages, or matching")
    @PostMapping
    public ResponseEntity<Void> block(@RequestBody Map<String, Long> body) {
        Long meId = AuthUser.id();
        if (meId == null) {
            return ResponseEntity.status(401).build();
        }
        blockService.blockUser(meId, body.get("targetUserId"));
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Unblock a user", description = "Removes block on a previously blocked user, restoring normal interaction capabilities")
    @DeleteMapping
    public ResponseEntity<Void> unblock(@RequestBody Map<String, Long> body) {
        Long meId = AuthUser.id();
        if (meId == null) {
            return ResponseEntity.status(401).build();
        }
        blockService.unblockUser(meId, body.get("targetUserId"));
        return ResponseEntity.ok().build();
    }
}

