package com.events.platform.exhibitor.controller;

import com.events.platform.common.response.ApiResponse;
import com.events.platform.exhibitor.dto.ExhibitorDtos;
import com.events.platform.exhibitor.service.ExhibitorPassService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ExhibitorPassController {

    private final ExhibitorPassService passService;

    @GetMapping("/api/exhibitors/{exhibitorId}/passes")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<ExhibitorDtos.PassView>> list(@PathVariable Long exhibitorId) {
        return ApiResponse.ok(passService.listFor(exhibitorId).stream()
                .map(ExhibitorDtos.PassView::from).toList());
    }

    @PostMapping("/api/exhibitors/{exhibitorId}/passes")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<ExhibitorDtos.PassView> issue(
            @PathVariable Long exhibitorId,
            @Valid @RequestBody ExhibitorDtos.PassCreate req
    ) {
        return ApiResponse.ok(ExhibitorDtos.PassView.from(passService.issue(exhibitorId, req)),
                "Pass issued");
    }

    @PostMapping("/api/passes/{id}/revoke")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<ExhibitorDtos.PassView> revoke(@PathVariable Long id) {
        return ApiResponse.ok(ExhibitorDtos.PassView.from(passService.revoke(id)),
                "Pass revoked");
    }

    @GetMapping("/api/passes/verify/{token}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER', 'STAFF')")
    public ApiResponse<ExhibitorDtos.PassView> verify(@PathVariable String token) {
        return ApiResponse.ok(ExhibitorDtos.PassView.from(passService.verify(token)));
    }
}
