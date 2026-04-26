package com.events.platform.site.dto;

import com.events.platform.site.entity.Page;
import com.events.platform.site.entity.SiteStatus;
import lombok.Builder;

import java.time.Instant;

@Builder
public record PageDto(
        Long id,
        Long siteId,
        String title,
        String slug,
        int ord,
        boolean home,
        SiteStatus status,
        String seoTitle,
        String seoDescription,
        Instant createdAt,
        Instant updatedAt
) {
    public static PageDto from(Page p) {
        return PageDto.builder()
                .id(p.getId())
                .siteId(p.getSite() == null ? null : p.getSite().getId())
                .title(p.getTitle())
                .slug(p.getSlug())
                .ord(p.getOrd())
                .home(p.isHome())
                .status(p.getStatus())
                .seoTitle(p.getSeoTitle())
                .seoDescription(p.getSeoDescription())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }
}
