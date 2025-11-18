package app.languageexchange.controller;

import app.languageexchange.domain.service.ReportService;
import app.languageexchange.dto.request.ReportUserRequestDto;
import app.languageexchange.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
@Tag(name = "Report", description = "User reporting endpoints")
public class ReportController {
    
    private final ReportService reportService;

    @Operation(summary = "Report a user", description = "Reports a user for inappropriate behavior with category and optional description")
    @PostMapping
    public ResponseEntity<Void> reportUser(@Valid @RequestBody ReportUserRequestDto req) {
        Long meId = AuthUser.id();
        if (meId == null) {
            return ResponseEntity.status(401).build();
        }
        reportService.reportUser(meId, req);
        return ResponseEntity.ok().build();
    }
}

