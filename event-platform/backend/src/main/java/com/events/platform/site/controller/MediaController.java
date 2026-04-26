package com.events.platform.site.controller;

import com.events.platform.common.pagination.PageRequestFactory;
import com.events.platform.common.response.ApiResponse;
import com.events.platform.common.response.PagedResponse;
import com.events.platform.site.dto.MediaDto;
import com.events.platform.site.service.MediaService;
import com.events.platform.user.entity.User;
import com.events.platform.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/media")
@RequiredArgsConstructor
public class MediaController {

    private final MediaService mediaService;
    private final UserService userService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PagedResponse<MediaDto.View>> list(
            @RequestParam(required = false) Long organizationId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort
    ) {
        var pageable = PageRequestFactory.of(page, size, sort == null ? "createdAt,desc" : sort);
        return ApiResponse.ok(PagedResponse.of(mediaService.list(organizationId, pageable), MediaDto.View::from));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<MediaDto.View> create(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody MediaDto.Create req
    ) {
        User user = userService.getByEmail(principal.getUsername());
        Long orgId = user.getOrganization() == null ? 1L : user.getOrganization().getId();
        return ApiResponse.ok(MediaDto.View.from(mediaService.create(orgId, user, req)), "Media added");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        mediaService.delete(id);
        return ApiResponse.message("Media deleted");
    }
}
