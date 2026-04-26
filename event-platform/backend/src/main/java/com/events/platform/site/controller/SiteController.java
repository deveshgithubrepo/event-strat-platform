package com.events.platform.site.controller;

import com.events.platform.common.pagination.PageRequestFactory;
import com.events.platform.common.response.ApiResponse;
import com.events.platform.common.response.PagedResponse;
import com.events.platform.site.dto.SiteDto;
import com.events.platform.site.dto.SiteRequests;
import com.events.platform.site.service.SiteService;
import com.events.platform.user.entity.User;
import com.events.platform.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sites")
@RequiredArgsConstructor
public class SiteController {

    private final SiteService siteService;
    private final UserService userService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PagedResponse<SiteDto>> list(
            @RequestParam(required = false) Long organizationId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort
    ) {
        var pageable = PageRequestFactory.of(page, size, sort);
        return ApiResponse.ok(PagedResponse.of(siteService.list(organizationId, pageable), SiteDto::from));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<SiteDto> getOne(@PathVariable Long id) {
        return ApiResponse.ok(SiteDto.from(siteService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<SiteDto> create(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody SiteRequests.CreateSite req
    ) {
        User user = userService.getByEmail(principal.getUsername());
        Long orgId = user.getOrganization() == null ? 1L : user.getOrganization().getId();
        return ApiResponse.ok(SiteDto.from(siteService.create(orgId, req)), "Site created");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<SiteDto> update(@PathVariable Long id,
                                       @Valid @RequestBody SiteRequests.UpdateSite req) {
        return ApiResponse.ok(SiteDto.from(siteService.update(id, req)), "Site updated");
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<SiteDto> publish(@PathVariable Long id) {
        return ApiResponse.ok(SiteDto.from(siteService.publish(id)), "Site published");
    }

    @PostMapping("/{id}/unpublish")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<SiteDto> unpublish(@PathVariable Long id) {
        return ApiResponse.ok(SiteDto.from(siteService.unpublish(id)), "Site unpublished");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        siteService.delete(id);
        return ApiResponse.message("Site deleted");
    }
}
