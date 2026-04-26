package com.events.platform.site.dto;

import com.events.platform.site.entity.MediaAsset;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;

import java.time.Instant;

public final class MediaDto {
    private MediaDto() {}

    @Builder
    public record View(
            Long id,
            Long organizationId,
            String name,
            String url,
            String mimeType,
            Long sizeBytes,
            String altText,
            Instant createdAt
    ) {
        public static View from(MediaAsset m) {
            return View.builder()
                    .id(m.getId())
                    .organizationId(m.getOrganization() == null ? null : m.getOrganization().getId())
                    .name(m.getName())
                    .url(m.getUrl())
                    .mimeType(m.getMimeType())
                    .sizeBytes(m.getSizeBytes())
                    .altText(m.getAltText())
                    .createdAt(m.getCreatedAt())
                    .build();
        }
    }

    public record Create(
            @NotBlank @Size(max = 255) String name,
            @NotBlank @Size(max = 1000) String url,
            @Size(max = 120) String mimeType,
            Long sizeBytes,
            @Size(max = 500) String altText
    ) {}
}
