package com.events.platform.conference.controller;

import com.events.platform.common.pagination.PageRequestFactory;
import com.events.platform.common.response.ApiResponse;
import com.events.platform.common.response.PagedResponse;
import com.events.platform.conference.dto.ConferenceDtos;
import com.events.platform.conference.service.SessionService;
import com.events.platform.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class SessionController {

    private final SessionService sessionService;
    private final UserService userService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PagedResponse<ConferenceDtos.SessionView>> list(
            @RequestParam(required = false) Long organizationId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort
    ) {
        var pageable = PageRequestFactory.of(page, size, sort == null ? "startsAt,asc" : sort);
        return ApiResponse.ok(PagedResponse.of(sessionService.list(organizationId, pageable),
                ConferenceDtos.SessionView::from));
    }

    @GetMapping("/schedule")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<ConferenceDtos.SessionView>> schedule(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(required = false) Long organizationId
    ) {
        Long orgId = organizationId;
        if (orgId == null) {
            var u = userService.getByEmail(principal.getUsername());
            orgId = u.getOrganization() == null ? 1L : u.getOrganization().getId();
        }
        return ApiResponse.ok(sessionService.schedule(orgId).stream()
                .map(ConferenceDtos.SessionView::from).toList());
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<ConferenceDtos.SessionView> getOne(@PathVariable Long id) {
        return ApiResponse.ok(ConferenceDtos.SessionView.from(sessionService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<ConferenceDtos.SessionView> create(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody ConferenceDtos.SessionCreate req
    ) {
        var u = userService.getByEmail(principal.getUsername());
        Long orgId = u.getOrganization() == null ? 1L : u.getOrganization().getId();
        return ApiResponse.ok(ConferenceDtos.SessionView.from(sessionService.create(orgId, req)),
                "Session created");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<ConferenceDtos.SessionView> update(
            @PathVariable Long id, @Valid @RequestBody ConferenceDtos.SessionUpdate req
    ) {
        return ApiResponse.ok(ConferenceDtos.SessionView.from(sessionService.update(id, req)),
                "Session updated");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        sessionService.delete(id);
        return ApiResponse.message("Session deleted");
    }
}
