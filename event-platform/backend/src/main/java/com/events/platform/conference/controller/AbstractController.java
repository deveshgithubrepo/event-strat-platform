package com.events.platform.conference.controller;

import com.events.platform.common.pagination.PageRequestFactory;
import com.events.platform.common.response.ApiResponse;
import com.events.platform.common.response.PagedResponse;
import com.events.platform.conference.dto.ConferenceDtos;
import com.events.platform.conference.entity.AbstractStatus;
import com.events.platform.conference.service.AbstractService;
import com.events.platform.user.entity.User;
import com.events.platform.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/abstracts")
@RequiredArgsConstructor
public class AbstractController {

    private final AbstractService abstractService;
    private final UserService userService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PagedResponse<ConferenceDtos.AbstractView>> list(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(required = false) AbstractStatus status,
            @RequestParam(required = false) Long organizationId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort
    ) {
        Long orgId = organizationId;
        if (orgId == null) {
            User u = userService.getByEmail(principal.getUsername());
            orgId = u.getOrganization() == null ? 1L : u.getOrganization().getId();
        }
        var pageable = PageRequestFactory.of(page, size, sort == null ? "submittedAt,desc" : sort);
        return ApiResponse.ok(PagedResponse.of(abstractService.list(orgId, status, pageable),
                a -> {
                    var sum = abstractService.reviewSummary(a.getId());
                    return ConferenceDtos.AbstractView.from(a, sum.count(), sum.average());
                }));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<ConferenceDtos.AbstractView> getOne(@PathVariable Long id) {
        var a = abstractService.getById(id);
        var sum = abstractService.reviewSummary(id);
        return ApiResponse.ok(ConferenceDtos.AbstractView.from(a, sum.count(), sum.average()));
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<ConferenceDtos.AbstractView> submit(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody ConferenceDtos.AbstractCreate req
    ) {
        User u = userService.getByEmail(principal.getUsername());
        Long orgId = u.getOrganization() == null ? 1L : u.getOrganization().getId();
        var a = abstractService.submit(orgId, u, req);
        return ApiResponse.ok(ConferenceDtos.AbstractView.from(a, 0, null), "Abstract submitted");
    }

    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<ConferenceDtos.AbstractView> update(
            @PathVariable Long id, @Valid @RequestBody ConferenceDtos.AbstractUpdate req
    ) {
        var a = abstractService.update(id, req);
        var sum = abstractService.reviewSummary(id);
        return ApiResponse.ok(ConferenceDtos.AbstractView.from(a, sum.count(), sum.average()), "Abstract updated");
    }

    @PostMapping("/{id}/decision")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<ConferenceDtos.AbstractView> decide(
            @PathVariable Long id, @Valid @RequestBody ConferenceDtos.AbstractDecision req
    ) {
        var a = abstractService.decide(id, req);
        var sum = abstractService.reviewSummary(id);
        return ApiResponse.ok(ConferenceDtos.AbstractView.from(a, sum.count(), sum.average()), "Decision recorded");
    }
}
