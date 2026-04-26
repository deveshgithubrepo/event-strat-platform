package com.events.platform.travel.controller;

import com.events.platform.common.pagination.PageRequestFactory;
import com.events.platform.common.response.ApiResponse;
import com.events.platform.common.response.PagedResponse;
import com.events.platform.travel.dto.TravelDtos;
import com.events.platform.travel.service.TravelService;
import com.events.platform.user.entity.User;
import com.events.platform.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/travel")
@RequiredArgsConstructor
public class TravelController {

    private final TravelService travelService;
    private final UserService userService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<PagedResponse<TravelDtos.View>> list(
            @AuthenticationPrincipal UserDetails principal,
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
        var pageable = PageRequestFactory.of(page, size, sort == null ? "requestedAt,desc" : sort);
        return ApiResponse.ok(PagedResponse.of(travelService.list(orgId, pageable), TravelDtos.View::from));
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<TravelDtos.View>> mine(@AuthenticationPrincipal UserDetails principal) {
        User u = userService.getByEmail(principal.getUsername());
        return ApiResponse.ok(travelService.listForUser(u.getId()).stream()
                .map(TravelDtos.View::from).toList());
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<TravelDtos.View> submit(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody TravelDtos.Create req
    ) {
        User u = userService.getByEmail(principal.getUsername());
        Long orgId = u.getOrganization() == null ? 1L : u.getOrganization().getId();
        return ApiResponse.ok(TravelDtos.View.from(travelService.submit(orgId, u, req)),
                "Travel request submitted");
    }

    @PostMapping("/{id}/decision")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<TravelDtos.View> decide(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long id, @Valid @RequestBody TravelDtos.Decision req
    ) {
        User u = userService.getByEmail(principal.getUsername());
        return ApiResponse.ok(TravelDtos.View.from(travelService.decide(id, u, req)),
                "Decision recorded");
    }

    @PostMapping("/{id}/book")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<TravelDtos.View> book(@PathVariable Long id,
                                              @Valid @RequestBody TravelDtos.BookingDetails req) {
        return ApiResponse.ok(TravelDtos.View.from(travelService.book(id, req)), "Travel booked");
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<TravelDtos.View> cancel(@PathVariable Long id) {
        return ApiResponse.ok(TravelDtos.View.from(travelService.cancel(id)), "Travel cancelled");
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<TravelDtos.View> complete(@PathVariable Long id) {
        return ApiResponse.ok(TravelDtos.View.from(travelService.complete(id)), "Travel completed");
    }
}
