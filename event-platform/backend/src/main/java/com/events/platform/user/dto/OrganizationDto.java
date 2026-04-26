package com.events.platform.user.dto;

import com.events.platform.user.entity.Organization;
import lombok.Builder;

import java.time.Instant;

@Builder
public record OrganizationDto(
        Long id,
        String name,
        String slug,
        String description,
        boolean active,
        Instant createdAt
) {
    public static OrganizationDto from(Organization o) {
        return OrganizationDto.builder()
                .id(o.getId())
                .name(o.getName())
                .slug(o.getSlug())
                .description(o.getDescription())
                .active(o.isActive())
                .createdAt(o.getCreatedAt())
                .build();
    }
}
