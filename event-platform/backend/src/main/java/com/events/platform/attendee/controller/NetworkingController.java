package com.events.platform.attendee.controller;

import com.events.platform.attendee.dto.AttendeeDtos;
import com.events.platform.attendee.entity.MeetingRequest;
import com.events.platform.attendee.service.NetworkingService;
import com.events.platform.common.response.ApiResponse;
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
@RequestMapping("/api/attendee/networking")
@RequiredArgsConstructor
public class NetworkingController {

    private final NetworkingService service;
    private final UserService userService;

    @GetMapping("/requests")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<AttendeeDtos.MeetingView>> mine(@AuthenticationPrincipal UserDetails principal) {
        User u = userService.getByEmail(principal.getUsername());
        return ApiResponse.ok(service.listForUser(u.getId()).stream()
                .map(AttendeeDtos.MeetingView::from).toList());
    }

    @PostMapping("/requests")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<AttendeeDtos.MeetingView> send(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody AttendeeDtos.MeetingCreate req
    ) {
        User u = userService.getByEmail(principal.getUsername());
        return ApiResponse.ok(AttendeeDtos.MeetingView.from(service.create(u, req)),
                "Connection request sent");
    }

    @PostMapping("/requests/{id}/accept")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<AttendeeDtos.MeetingView> accept(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long id
    ) {
        User u = userService.getByEmail(principal.getUsername());
        return ApiResponse.ok(AttendeeDtos.MeetingView.from(
                service.respond(id, u, MeetingRequest.Status.ACCEPTED)), "Accepted");
    }

    @PostMapping("/requests/{id}/decline")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<AttendeeDtos.MeetingView> decline(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long id
    ) {
        User u = userService.getByEmail(principal.getUsername());
        return ApiResponse.ok(AttendeeDtos.MeetingView.from(
                service.respond(id, u, MeetingRequest.Status.DECLINED)), "Declined");
    }

    @PostMapping("/requests/{id}/cancel")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<AttendeeDtos.MeetingView> cancel(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long id
    ) {
        User u = userService.getByEmail(principal.getUsername());
        return ApiResponse.ok(AttendeeDtos.MeetingView.from(service.cancel(id, u)), "Cancelled");
    }
}
