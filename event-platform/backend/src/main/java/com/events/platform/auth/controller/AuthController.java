package com.events.platform.auth.controller;

import com.events.platform.auth.dto.AuthResponse;
import com.events.platform.auth.dto.LoginRequest;
import com.events.platform.auth.dto.RefreshTokenRequest;
import com.events.platform.auth.dto.SignupRequest;
import com.events.platform.auth.service.AuthService;
import com.events.platform.common.exception.UnauthorizedException;
import com.events.platform.common.response.ApiResponse;
import com.events.platform.user.dto.UserDto;
import com.events.platform.user.entity.User;
import com.events.platform.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    @PostMapping("/signup")
    public ApiResponse<AuthResponse> signup(@Valid @RequestBody SignupRequest req) {
        return ApiResponse.ok(authService.signup(req), "Account created");
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest req) {
        return ApiResponse.ok(authService.login(req), "Login successful");
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest req) {
        return ApiResponse.ok(authService.refresh(req.refreshToken()));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@Valid @RequestBody RefreshTokenRequest req) {
        authService.logout(req.refreshToken());
        return ApiResponse.message("Logged out");
    }

    @GetMapping("/me")
    public ApiResponse<UserDto> me(@AuthenticationPrincipal UserDetails principal) {
        if (principal == null) throw new UnauthorizedException("Not authenticated");
        User user = userService.getByEmail(principal.getUsername());
        return ApiResponse.ok(UserDto.from(user));
    }
}
