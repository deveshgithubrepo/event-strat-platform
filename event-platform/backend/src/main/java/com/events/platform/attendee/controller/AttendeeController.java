package com.events.platform.attendee.controller;

import com.events.platform.attendee.dto.AttendeeDtos;
import com.events.platform.attendee.entity.AttendeeProfile;
import com.events.platform.attendee.service.AttendeeProfileService;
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
@RequestMapping("/api/attendee")
@RequiredArgsConstructor
public class AttendeeController {

    private final AttendeeProfileService profileService;
    private final UserService userService;

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<AttendeeDtos.ProfileView> me(@AuthenticationPrincipal UserDetails principal) {
        User u = userService.getByEmail(principal.getUsername());
        AttendeeProfile p = profileService.getOrCreateForUser(u);
        return ApiResponse.ok(AttendeeDtos.ProfileView.from(p));
    }

    @PutMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<AttendeeDtos.ProfileView> update(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody AttendeeDtos.ProfileUpdate req
    ) {
        User u = userService.getByEmail(principal.getUsername());
        profileService.getOrCreateForUser(u);  // ensure exists
        AttendeeProfile updated = profileService.update(u.getId(), req);
        return ApiResponse.ok(AttendeeDtos.ProfileView.from(updated), "Profile updated");
    }

    @GetMapping("/directory")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<AttendeeDtos.DirectoryEntry>> search(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(name = "q") String q
    ) {
        User u = userService.getByEmail(principal.getUsername());
        Long orgId = u.getOrganization() == null ? null : u.getOrganization().getId();
        return ApiResponse.ok(profileService.search(q, orgId).stream()
                .filter(p -> !p.getUser().getId().equals(u.getId()))
                .map(AttendeeDtos.DirectoryEntry::from)
                .toList());
    }
}
