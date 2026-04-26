package com.events.platform.form.dto;

import com.events.platform.form.entity.Form;
import com.events.platform.form.entity.FormStatus;
import lombok.Builder;

import java.time.Instant;

@Builder
public record FormDto(
        Long id,
        Long organizationId,
        Long siteId,
        String name,
        String slug,
        String description,
        boolean multiStep,
        FormStatus status,
        String successMessage,
        Instant createdAt,
        Instant updatedAt
) {
    public static FormDto from(Form f) {
        return FormDto.builder()
                .id(f.getId())
                .organizationId(f.getOrganization() == null ? null : f.getOrganization().getId())
                .siteId(f.getSite() == null ? null : f.getSite().getId())
                .name(f.getName())
                .slug(f.getSlug())
                .description(f.getDescription())
                .multiStep(f.isMultiStep())
                .status(f.getStatus())
                .successMessage(f.getSuccessMessage())
                .createdAt(f.getCreatedAt())
                .updatedAt(f.getUpdatedAt())
                .build();
    }
}
