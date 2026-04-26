package com.events.platform.analytics.controller;

import com.events.platform.analytics.dto.AnalyticsDtos;
import com.events.platform.analytics.service.AnalyticsService;
import com.events.platform.common.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService service;

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<AnalyticsDtos.Overview> overview() {
        return ApiResponse.ok(service.overview());
    }

    @GetMapping("/registrations")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<AnalyticsDtos.TimeSeries> registrations(@RequestParam(defaultValue = "30") int days) {
        return ApiResponse.ok(service.registrationsByDay(Math.min(Math.max(1, days), 365)));
    }

    @GetMapping("/revenue")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<AnalyticsDtos.TimeSeries> revenue(@RequestParam(defaultValue = "30") int days) {
        return ApiResponse.ok(service.paymentsByDay(Math.min(Math.max(1, days), 365)));
    }

    @GetMapping("/sessions/top")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<List<AnalyticsDtos.TopItem>> topSessions(@RequestParam(defaultValue = "5") int limit) {
        return ApiResponse.ok(service.topSessionsByBookmarks(Math.min(Math.max(1, limit), 50)));
    }

    @GetMapping("/sessions/by-track")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<List<AnalyticsDtos.TopItem>> sessionsByTrack() {
        return ApiResponse.ok(service.sessionsByTrack());
    }

    @GetMapping("/engagement")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<AnalyticsDtos.EngagementSummary> engagement() {
        return ApiResponse.ok(service.engagement());
    }

    @GetMapping("/funnel")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<List<AnalyticsDtos.FunnelStep>> funnel() {
        return ApiResponse.ok(service.registrationFunnel());
    }
}
