package com.events.platform.attendee.controller;

import com.events.platform.attendee.dto.AttendeeDtos;
import com.events.platform.attendee.service.AgendaService;
import com.events.platform.common.response.ApiResponse;
import com.events.platform.user.entity.User;
import com.events.platform.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/attendee/agenda")
@RequiredArgsConstructor
public class AgendaController {

    private final AgendaService agendaService;
    private final UserService userService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<AttendeeDtos.AgendaEntry>> myAgenda(@AuthenticationPrincipal UserDetails principal) {
        User u = userService.getByEmail(principal.getUsername());
        return ApiResponse.ok(agendaService.myAgenda(u.getId()).stream()
                .map(AttendeeDtos.AgendaEntry::from).toList());
    }

    @PostMapping("/{sessionId}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<AttendeeDtos.AgendaEntry> bookmark(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long sessionId
    ) {
        User u = userService.getByEmail(principal.getUsername());
        return ApiResponse.ok(AttendeeDtos.AgendaEntry.from(agendaService.bookmark(u, sessionId)),
                "Session bookmarked");
    }

    @DeleteMapping("/{sessionId}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<Void> unbookmark(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long sessionId
    ) {
        User u = userService.getByEmail(principal.getUsername());
        agendaService.unbookmark(u.getId(), sessionId);
        return ApiResponse.message("Removed from agenda");
    }

    @PostMapping("/{sessionId}/attended")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<AttendeeDtos.AgendaEntry> markAttended(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long sessionId,
            @RequestParam(defaultValue = "true") boolean attended
    ) {
        User u = userService.getByEmail(principal.getUsername());
        return ApiResponse.ok(AttendeeDtos.AgendaEntry.from(
                agendaService.markAttended(u.getId(), sessionId, attended)));
    }
}
