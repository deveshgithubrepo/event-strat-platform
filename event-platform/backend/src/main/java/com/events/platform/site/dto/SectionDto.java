package com.events.platform.site.dto;

import com.events.platform.site.entity.Section;
import com.events.platform.site.entity.SectionType;
import lombok.Builder;

import java.time.Instant;
import java.util.Map;

@Builder
public record SectionDto(
        Long id,
        Long pageId,
        SectionType type,
        int ord,
        Map<String, Object> props,
        boolean visible,
        Instant createdAt,
        Instant updatedAt
) {
    public static SectionDto from(Section s) {
        return SectionDto.builder()
                .id(s.getId())
                .pageId(s.getPage() == null ? null : s.getPage().getId())
                .type(s.getType())
                .ord(s.getOrd())
                .props(s.getProps())
                .visible(s.isVisible())
                .createdAt(s.getCreatedAt())
                .updatedAt(s.getUpdatedAt())
                .build();
    }
}
