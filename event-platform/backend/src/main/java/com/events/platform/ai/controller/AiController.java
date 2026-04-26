package com.events.platform.ai.controller;

import com.events.platform.ai.dto.AiDtos;
import com.events.platform.ai.service.ChatAssistantService;
import com.events.platform.ai.service.ContentGenerationService;
import com.events.platform.ai.service.MatchMakingService;
import com.events.platform.ai.service.RecommendationService;
import com.events.platform.common.response.ApiResponse;
import com.events.platform.user.entity.User;
import com.events.platform.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final ChatAssistantService chat;
    private final RecommendationService recommendations;
    private final MatchMakingService matchMaking;
    private final ContentGenerationService content;
    private final UserService userService;

    @PostMapping("/chat")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<AiDtos.ChatResponse> chat(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody AiDtos.ChatRequest req
    ) {
        User u = userService.getByEmail(principal.getUsername());
        return ApiResponse.ok(chat.chat(u, req));
    }

    @GetMapping("/recommendations/sessions")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<AiDtos.SessionRecommendation>> recommendSessions(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(defaultValue = "5") int limit
    ) {
        User u = userService.getByEmail(principal.getUsername());
        return ApiResponse.ok(recommendations.recommendSessions(u, Math.min(Math.max(1, limit), 20)));
    }

    @GetMapping("/recommendations/connections")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<AiDtos.ConnectionRecommendation>> recommendConnections(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(defaultValue = "5") int limit
    ) {
        User u = userService.getByEmail(principal.getUsername());
        return ApiResponse.ok(recommendations.recommendConnections(u, Math.min(Math.max(1, limit), 20)));
    }

    @PostMapping("/match")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<AiDtos.MatchScore> match(@Valid @RequestBody AiDtos.MatchRequest req) {
        return ApiResponse.ok(matchMaking.match(req.userIdA(), req.userIdB()));
    }

    @PostMapping("/generate/email")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<AiDtos.GeneratedEmail> generateEmail(
            @Valid @RequestBody AiDtos.EmailGenerateRequest req
    ) {
        return ApiResponse.ok(content.generateEmail(req));
    }

    @PostMapping("/generate/session-description")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<AiDtos.GeneratedText> polishSession(
            @Valid @RequestBody AiDtos.SessionDescriptionRequest req
    ) {
        return ApiResponse.ok(content.polishSessionDescription(req));
    }

    @PostMapping("/generate/bio")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<AiDtos.GeneratedText> generateBio(@Valid @RequestBody AiDtos.BioRequest req) {
        return ApiResponse.ok(content.generateBio(req));
    }
}
