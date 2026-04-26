package com.events.platform.exhibitor.controller;

import com.events.platform.common.pagination.PageRequestFactory;
import com.events.platform.common.response.ApiResponse;
import com.events.platform.common.response.PagedResponse;
import com.events.platform.exhibitor.dto.ExhibitorDtos;
import com.events.platform.exhibitor.service.BoothService;
import com.events.platform.exhibitor.service.ExhibitorService;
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
@RequiredArgsConstructor
public class BoothController {

    private final BoothService boothService;
    private final ExhibitorService exhibitorService;
    private final UserService userService;

    @GetMapping("/api/booths")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PagedResponse<ExhibitorDtos.BoothView>> list(
            @RequestParam(required = false) Long organizationId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort
    ) {
        var pageable = PageRequestFactory.of(page, size, sort == null ? "code,asc" : sort);
        return ApiResponse.ok(PagedResponse.of(boothService.list(organizationId, pageable),
                ExhibitorDtos.BoothView::from));
    }

    @GetMapping("/api/booths/available")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<ExhibitorDtos.BoothView>> available(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(required = false) Long organizationId
    ) {
        Long orgId = organizationId;
        if (orgId == null) {
            User u = userService.getByEmail(principal.getUsername());
            orgId = u.getOrganization() == null ? 1L : u.getOrganization().getId();
        }
        return ApiResponse.ok(boothService.listAvailable(orgId).stream()
                .map(ExhibitorDtos.BoothView::from).toList());
    }

    @PostMapping("/api/booths")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<ExhibitorDtos.BoothView> create(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody ExhibitorDtos.BoothCreate req
    ) {
        User u = userService.getByEmail(principal.getUsername());
        Long orgId = u.getOrganization() == null ? 1L : u.getOrganization().getId();
        return ApiResponse.ok(ExhibitorDtos.BoothView.from(boothService.create(orgId, req)),
                "Booth created");
    }

    @PostMapping("/api/booths/book")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<ExhibitorDtos.BookingView> book(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody ExhibitorDtos.BookingCreate req
    ) {
        User u = userService.getByEmail(principal.getUsername());
        Long orgId = u.getOrganization() == null ? 1L : u.getOrganization().getId();
        var exhibitor = exhibitorService.getOrCreateForUser(orgId, u, u.fullName(), u.getEmail());
        var booking = boothService.book(exhibitor.getId(), req);
        return ApiResponse.ok(ExhibitorDtos.BookingView.from(booking), "Booth reserved");
    }

    @GetMapping("/api/exhibitors/{exhibitorId}/bookings")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<ExhibitorDtos.BookingView>> listForExhibitor(@PathVariable Long exhibitorId) {
        return ApiResponse.ok(boothService.listBookingsForExhibitor(exhibitorId).stream()
                .map(ExhibitorDtos.BookingView::from).toList());
    }

    @PostMapping("/api/bookings/{id}/cancel")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<Void> cancel(@PathVariable Long id) {
        boothService.cancel(id);
        return ApiResponse.message("Booking cancelled");
    }
}
