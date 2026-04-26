package com.events.platform.site.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class SiteRequests {
    private SiteRequests() {}

    public record CreateSite(
            @NotBlank @Size(max = 255) String name,
            @NotBlank @Size(max = 120) @Pattern(regexp = "^[a-z0-9](?:[a-z0-9-]*[a-z0-9])?$",
                    message = "slug must be lowercase, hyphen-separated") String slug,
            @Size(max = 120) String subdomain,
            String description
    ) {}

    public record UpdateSite(
            @Size(max = 255) String name,
            @Size(max = 120) String subdomain,
            String description,
            @Size(max = 20) String primaryColor,
            @Size(max = 20) String secondaryColor,
            @Size(max = 1000) String logoUrl,
            @Size(max = 1000) String faviconUrl,
            @Size(max = 50) String theme
    ) {}
}
