package com.events.platform.user.controller;

import com.events.platform.common.exception.UnauthorizedException;
import com.events.platform.common.pagination.PageRequestFactory;
import com.events.platform.common.response.ApiResponse;
import com.events.platform.common.response.PagedResponse;
import com.events.platform.user.dto.UpdateProfileRequest;
import com.events.platform.user.dto.UserDto;
import com.events.platform.user.entity.User;
import com.events.platform.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ApiResponse<UserDto> me(@AuthenticationPrincipal UserDetails principal) {
        if (principal == null) throw new UnauthorizedException("Not authenticated");
        User user = userService.getByEmail(principal.getUsername());
        return ApiResponse.ok(UserDto.from(user));
    }

    @PutMapping("/me")
    public ApiResponse<UserDto> updateMe(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody UpdateProfileRequest req
    ) {
        if (principal == null) throw new UnauthorizedException("Not authenticated");
        User current = userService.getByEmail(principal.getUsername());
        User updated = userService.updateProfile(current.getId(), req);
        return ApiResponse.ok(UserDto.from(updated), "Profile updated");
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<UserDto> getOne(@PathVariable Long id) {
        return ApiResponse.ok(UserDto.from(userService.getById(id)));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PagedResponse<UserDto>> list(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort
    ) {
        var pageable = PageRequestFactory.of(page, size, sort);
        return ApiResponse.ok(PagedResponse.of(userService.list(pageable), UserDto::from));
    }

    @PostMapping("/{id}/disable")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> disable(@PathVariable Long id) {
        userService.disableUser(id);
        return ApiResponse.message("User disabled");
    }

    @PostMapping("/{id}/enable")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> enable(@PathVariable Long id) {
        userService.enableUser(id);
        return ApiResponse.message("User enabled");
    }
}
