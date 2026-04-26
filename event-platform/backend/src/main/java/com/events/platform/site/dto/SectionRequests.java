package com.events.platform.site.dto;

import com.events.platform.site.entity.SectionType;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Map;

public final class SectionRequests {
    private SectionRequests() {}

    public record CreateSection(
            @NotNull SectionType type,
            Map<String, Object> props,
            Boolean visible
    ) {}

    public record UpdateSection(
            SectionType type,
            Map<String, Object> props,
            Boolean visible
    ) {}

    public record ReorderSections(List<Long> sectionIds) {}
}
