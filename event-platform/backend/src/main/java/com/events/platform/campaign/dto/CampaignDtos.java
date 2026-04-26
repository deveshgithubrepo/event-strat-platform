package com.events.platform.campaign.dto;

import com.events.platform.campaign.entity.Campaign;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;

import java.time.Instant;
import java.util.Map;

public final class CampaignDtos {
    private CampaignDtos() {}

    @Builder
    public record View(
            Long id, Long organizationId, String name,
            Campaign.Channel channel, Campaign.Status status, Campaign.Audience audience,
            Map<String, Object> audienceFilter, String subject, String body,
            Instant scheduledAt, Instant sentAt,
            long sentCount, long failedCount, Long createdBy,
            Instant createdAt
    ) {
        public static View from(Campaign c) {
            return View.builder()
                    .id(c.getId())
                    .organizationId(c.getOrganization() == null ? null : c.getOrganization().getId())
                    .name(c.getName())
                    .channel(c.getChannel()).status(c.getStatus()).audience(c.getAudience())
                    .audienceFilter(c.getAudienceFilter())
                    .subject(c.getSubject()).body(c.getBody())
                    .scheduledAt(c.getScheduledAt()).sentAt(c.getSentAt())
                    .sentCount(c.getSentCount()).failedCount(c.getFailedCount())
                    .createdBy(c.getCreatedBy() == null ? null : c.getCreatedBy().getId())
                    .createdAt(c.getCreatedAt())
                    .build();
        }
    }

    public record Create(
            @NotBlank @Size(max = 255) String name,
            @NotNull Campaign.Channel channel,
            Campaign.Audience audience,
            Map<String, Object> audienceFilter,
            @Size(max = 255) String subject,
            String body,
            Instant scheduledAt
    ) {}

    public record Update(
            @Size(max = 255) String name,
            Campaign.Channel channel,
            Campaign.Audience audience,
            Map<String, Object> audienceFilter,
            @Size(max = 255) String subject,
            String body,
            Instant scheduledAt
    ) {}

    public record SendResult(long sent, long failed, long skipped) {}
}
