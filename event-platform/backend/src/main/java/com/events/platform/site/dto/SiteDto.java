package com.events.platform.site.dto;

import com.events.platform.site.entity.EventSite;
import com.events.platform.site.entity.SiteStatus;
import lombok.Builder;

import java.time.Instant;

@Builder
public record SiteDto(
        Long id,
        Long organizationId,
        String name,
        String slug,
        String subdomain,
        String description,
        String primaryColor,
        String secondaryColor,
        String logoUrl,
        String faviconUrl,
        String theme,
        SiteStatus status,
        Instant publishedAt,
        Instant createdAt,
        Instant updatedAt
) {
    public static SiteDto from(EventSite s) {
        return SiteDto.builder()
                .id(s.getId())
                .organizationId(s.getOrganization() == null ? null : s.getOrganization().getId())
                .name(s.getName())
                .slug(s.getSlug())
                .subdomain(s.getSubdomain())
                .description(s.getDescription())
                .primaryColor(s.getPrimaryColor())
                .secondaryColor(s.getSecondaryColor())
                .logoUrl(s.getLogoUrl())
                .faviconUrl(s.getFaviconUrl())
                .theme(s.getTheme())
                .status(s.getStatus())
                .publishedAt(s.getPublishedAt())
                .createdAt(s.getCreatedAt())
                .updatedAt(s.getUpdatedAt())
                .build();
    }
}
