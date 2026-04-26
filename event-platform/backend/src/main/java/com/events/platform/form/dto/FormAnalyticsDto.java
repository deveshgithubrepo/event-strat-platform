package com.events.platform.form.dto;

import lombok.Builder;

@Builder
public record FormAnalyticsDto(
        Long formId,
        String formSlug,
        long totalSubmissions,
        long submissionsLast24h,
        long submissionsLast7d
) {}
