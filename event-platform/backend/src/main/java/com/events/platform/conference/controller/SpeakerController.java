package com.events.platform.conference.controller;

import com.events.platform.common.pagination.PageRequestFactory;
import com.events.platform.common.response.ApiResponse;
import com.events.platform.common.response.PagedResponse;
import com.events.platform.conference.dto.ConferenceDtos;
import com.events.platform.conference.service.SpeakerService;
import com.events.platform.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/speakers")
@RequiredArgsConstructor
public class SpeakerController {

    private final SpeakerService speakerService;
    private final UserService userService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PagedResponse<ConferenceDtos.SpeakerView>> list(
            @RequestParam(required = false) Long organizationId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort
    ) {
        var pageable = PageRequestFactory.of(page, size, sort == null ? "name,asc" : sort);
        return ApiResponse.ok(PagedResponse.of(speakerService.list(organizationId, pageable),
                ConferenceDtos.SpeakerView::from));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<ConferenceDtos.SpeakerView> getOne(@PathVariable Long id) {
        return ApiResponse.ok(ConferenceDtos.SpeakerView.from(speakerService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<ConferenceDtos.SpeakerView> create(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody ConferenceDtos.SpeakerCreate req
    ) {
        var u = userService.getByEmail(principal.getUsername());
        Long orgId = u.getOrganization() == null ? 1L : u.getOrganization().getId();
        return ApiResponse.ok(ConferenceDtos.SpeakerView.from(speakerService.create(orgId, req)),
                "Speaker added");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<ConferenceDtos.SpeakerView> update(
            @PathVariable Long id, @Valid @RequestBody ConferenceDtos.SpeakerUpdate req
    ) {
        return ApiResponse.ok(ConferenceDtos.SpeakerView.from(speakerService.update(id, req)),
                "Speaker updated");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        speakerService.delete(id);
        return ApiResponse.message("Speaker deleted");
    }
}
