package com.events.platform.ops.controller;

import com.events.platform.common.pagination.PageRequestFactory;
import com.events.platform.common.response.ApiResponse;
import com.events.platform.common.response.PagedResponse;
import com.events.platform.ops.dto.OpsDtos;
import com.events.platform.ops.service.AccessLogService;
import com.events.platform.user.entity.User;
import com.events.platform.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/access")
@RequiredArgsConstructor
public class AccessLogController {

    private final AccessLogService service;
    private final UserService userService;

    @PostMapping("/scan")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER', 'STAFF')")
    public ApiResponse<OpsDtos.ScanResult> scan(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody OpsDtos.ScanRequest req
    ) {
        User u = userService.getByEmail(principal.getUsername());
        var result = service.scan(req, u);
        return ApiResponse.ok(result, result.granted() ? "Access granted" : "Access denied");
    }

    @GetMapping("/logs")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<PagedResponse<OpsDtos.AccessLogView>> list(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(required = false) Long organizationId,
            @RequestParam(required = false) String qrToken,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort
    ) {
        Long orgId = organizationId;
        if (orgId == null) {
            User u = userService.getByEmail(principal.getUsername());
            orgId = u.getOrganization() == null ? 1L : u.getOrganization().getId();
        }
        var pageable = PageRequestFactory.of(page, size, sort == null ? "scannedAt,desc" : sort);
        var data = qrToken != null
                ? service.listByToken(qrToken, pageable)
                : service.list(orgId, pageable);
        return ApiResponse.ok(PagedResponse.of(data, OpsDtos.AccessLogView::from));
    }
}
