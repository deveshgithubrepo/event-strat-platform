package com.events.platform.conference.controller;

import com.events.platform.common.response.ApiResponse;
import com.events.platform.conference.dto.ConferenceDtos;
import com.events.platform.conference.service.TrackService;
import com.events.platform.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tracks")
@RequiredArgsConstructor
public class TrackController {

    private final TrackService trackService;
    private final UserService userService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<ConferenceDtos.TrackView>> list(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(required = false) Long organizationId
    ) {
        Long orgId = organizationId;
        if (orgId == null) {
            var u = userService.getByEmail(principal.getUsername());
            orgId = u.getOrganization() == null ? 1L : u.getOrganization().getId();
        }
        return ApiResponse.ok(trackService.list(orgId).stream()
                .map(ConferenceDtos.TrackView::from).toList());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<ConferenceDtos.TrackView> create(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody ConferenceDtos.TrackCreate req
    ) {
        var u = userService.getByEmail(principal.getUsername());
        Long orgId = u.getOrganization() == null ? 1L : u.getOrganization().getId();
        return ApiResponse.ok(ConferenceDtos.TrackView.from(trackService.create(orgId, req)),
                "Track created");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<ConferenceDtos.TrackView> update(@PathVariable Long id,
                                                        @Valid @RequestBody ConferenceDtos.TrackUpdate req) {
        return ApiResponse.ok(ConferenceDtos.TrackView.from(trackService.update(id, req)),
                "Track updated");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        trackService.delete(id);
        return ApiResponse.message("Track deleted");
    }
}
