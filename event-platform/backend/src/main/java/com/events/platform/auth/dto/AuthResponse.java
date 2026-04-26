package com.events.platform.auth.dto;

import com.events.platform.user.dto.UserDto;
import lombok.Builder;

@Builder
public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInSeconds,
        UserDto user
) {}
