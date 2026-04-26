package com.events.platform.exhibitor.controller;

import com.events.platform.common.exception.UnauthorizedException;
import com.events.platform.common.pagination.PageRequestFactory;
import com.events.platform.common.response.ApiResponse;
import com.events.platform.common.response.PagedResponse;
import com.events.platform.exhibitor.dto.ExhibitorDtos;
import com.events.platform.exhibitor.entity.Exhibitor;
import com.events.platform.exhibitor.service.ExhibitorService;
import com.events.platform.user.entity.User;
import com.events.platform.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/exhibitors")
@RequiredArgsConstructor
public class ExhibitorController {

    private final ExhibitorService exhibitorService;
    private final UserService userService;

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<ExhibitorDtos.ExhibitorView> me(@AuthenticationPrincipal UserDetails principal) {
        if (principal == null) throw new UnauthorizedException("Not authenticated");
        User u = userService.getByEmail(principal.getUsername());
        Long orgId = u.getOrganization() == null ? 1L : u.getOrganization().getId();
        Exhibitor e = exhibitorService.getOrCreateForUser(orgId, u, u.fullName(), u.getEmail());
        return ApiResponse.ok(ExhibitorDtos.ExhibitorView.from(e));
    }

    @PutMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<ExhibitorDtos.ExhibitorView> updateMe(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody ExhibitorDtos.ExhibitorUpdate req
    ) {
        User u = userService.getByEmail(principal.getUsername());
        Long orgId = u.getOrganization() == null ? 1L : u.getOrganization().getId();
        Exhibitor e = exhibitorService.getOrCreateForUser(orgId, u, u.fullName(), u.getEmail());
        // exhibitor cannot self-promote status
        var redacted = new ExhibitorDtos.ExhibitorUpdate(
                req.companyName(), req.contactEmail(), req.contactPhone(),
                req.website(), req.logoUrl(), req.description(), null);
        return ApiResponse.ok(ExhibitorDtos.ExhibitorView.from(exhibitorService.update(e.getId(), redacted)),
                "Exhibitor updated");
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<PagedResponse<ExhibitorDtos.ExhibitorView>> list(
            @RequestParam(required = false) Long organizationId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort
    ) {
        var pageable = PageRequestFactory.of(page, size, sort);
        return ApiResponse.ok(PagedResponse.of(exhibitorService.list(organizationId, pageable),
                ExhibitorDtos.ExhibitorView::from));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<ExhibitorDtos.ExhibitorView> getOne(@PathVariable Long id) {
        return ApiResponse.ok(ExhibitorDtos.ExhibitorView.from(exhibitorService.getById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<ExhibitorDtos.ExhibitorView> updateOne(
            @PathVariable Long id,
            @Valid @RequestBody ExhibitorDtos.ExhibitorUpdate req
    ) {
        return ApiResponse.ok(ExhibitorDtos.ExhibitorView.from(exhibitorService.update(id, req)),
                "Exhibitor updated");
    }
}
