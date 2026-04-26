package com.events.platform.campaign.controller;

import com.events.platform.campaign.dto.CampaignDtos;
import com.events.platform.campaign.service.CampaignService;
import com.events.platform.common.pagination.PageRequestFactory;
import com.events.platform.common.response.ApiResponse;
import com.events.platform.common.response.PagedResponse;
import com.events.platform.user.entity.User;
import com.events.platform.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/campaigns")
@RequiredArgsConstructor
public class CampaignController {

    private final CampaignService service;
    private final UserService userService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<PagedResponse<CampaignDtos.View>> list(
            @RequestParam(required = false) Long organizationId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort
    ) {
        var pageable = PageRequestFactory.of(page, size, sort == null ? "createdAt,desc" : sort);
        return ApiResponse.ok(PagedResponse.of(service.list(organizationId, pageable), CampaignDtos.View::from));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<CampaignDtos.View> getOne(@PathVariable Long id) {
        return ApiResponse.ok(CampaignDtos.View.from(service.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<CampaignDtos.View> create(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody CampaignDtos.Create req
    ) {
        User u = userService.getByEmail(principal.getUsername());
        Long orgId = u.getOrganization() == null ? 1L : u.getOrganization().getId();
        return ApiResponse.ok(CampaignDtos.View.from(service.create(orgId, u, req)), "Campaign created");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<CampaignDtos.View> update(@PathVariable Long id,
                                                  @Valid @RequestBody CampaignDtos.Update req) {
        return ApiResponse.ok(CampaignDtos.View.from(service.update(id, req)), "Campaign updated");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ApiResponse.message("Campaign deleted");
    }

    @PostMapping("/{id}/send")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<CampaignDtos.SendResult> sendNow(@PathVariable Long id) {
        return ApiResponse.ok(service.sendNow(id), "Campaign dispatched");
    }
}
