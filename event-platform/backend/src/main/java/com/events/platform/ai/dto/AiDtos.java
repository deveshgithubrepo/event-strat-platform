package com.events.platform.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;

import java.util.List;

public final class AiDtos {
    private AiDtos() {}

    public record ChatRequest(
            @NotBlank @Size(max = 4000) String message,
            List<ChatTurn> history
    ) {}

    public record ChatTurn(@NotBlank String role, @NotBlank String content) {}

    public record ChatResponse(String reply, boolean live) {}

    @Builder
    public record SessionRecommendation(
            Long sessionId, String title, String trackName, String startsAt,
            int score, String reason
    ) {}

    @Builder
    public record ConnectionRecommendation(
            Long userId, String name, String headline, String company,
            int score, String reason, List<String> sharedInterests
    ) {}

    public record MatchRequest(@NotNull Long userIdA, @NotNull Long userIdB) {}

    @Builder
    public record MatchScore(
            Long userIdA, Long userIdB,
            int score, String summary, List<String> sharedInterests, List<String> conversationStarters
    ) {}

    public record EmailGenerateRequest(
            @NotBlank String purpose,
            @Size(max = 500) String audience,
            @Size(max = 500) String tone,
            @Size(max = 1000) String keyPoints
    ) {}

    public record GeneratedEmail(String subject, String body) {}

    public record SessionDescriptionRequest(
            @NotBlank String title,
            @Size(max = 500) String track,
            @Size(max = 500) String speakerNames,
            @Size(max = 1000) String draft
    ) {}

    public record BioRequest(
            @NotBlank String name,
            @Size(max = 255) String roleTitle,
            @Size(max = 255) String company,
            @Size(max = 1000) String highlights
    ) {}

    public record GeneratedText(String text) {}
}
