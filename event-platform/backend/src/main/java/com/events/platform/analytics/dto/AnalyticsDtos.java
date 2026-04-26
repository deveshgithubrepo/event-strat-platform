package com.events.platform.analytics.dto;

import lombok.Builder;

import java.time.LocalDate;
import java.util.List;

public final class AnalyticsDtos {
    private AnalyticsDtos() {}

    @Builder
    public record Overview(
            long totalUsers, long totalAttendees, long totalExhibitors, long totalSpeakers,
            long totalSessions, long bookedBooths, long openTasks,
            long unreadMessages, long submissions,
            RevenueSummary revenue
    ) {}

    @Builder
    public record RevenueSummary(
            long capturedCents, long pendingCents, long refundedCents, String currency,
            long capturedCount, long pendingCount
    ) {}

    @Builder
    public record TimeSeriesPoint(LocalDate date, long count) {}

    @Builder
    public record TimeSeries(String label, List<TimeSeriesPoint> points) {}

    @Builder
    public record TopItem(String label, long value, String secondary) {}

    @Builder
    public record FunnelStep(String label, long count) {}

    @Builder
    public record EngagementSummary(
            long messagesSent, long meetingRequests, long acceptedConnections,
            long agendaBookmarks, long formSubmissions, long accessScans
    ) {}
}
