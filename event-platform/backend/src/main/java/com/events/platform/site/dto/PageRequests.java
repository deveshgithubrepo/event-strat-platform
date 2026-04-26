package com.events.platform.site.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class PageRequests {
    private PageRequests() {}

    public record CreatePage(
            @NotBlank @Size(max = 255) String title,
            @NotBlank @Size(max = 120) @Pattern(regexp = "^[a-z0-9](?:[a-z0-9-]*[a-z0-9])?$") String slug,
            Boolean home,
            @Size(max = 255) String seoTitle,
            @Size(max = 500) String seoDescription
    ) {}

    public record UpdatePage(
            @Size(max = 255) String title,
            @Size(max = 120) String slug,
            Boolean home,
            @Size(max = 255) String seoTitle,
            @Size(max = 500) String seoDescription
    ) {}

    public record ReorderPages(List<Long> pageIds) {}
}
