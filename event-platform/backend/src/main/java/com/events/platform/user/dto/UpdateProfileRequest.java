package com.events.platform.user.dto;

import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @Size(max = 120) String firstName,
        @Size(max = 120) String lastName,
        @Size(max = 40) String phone,
        @Size(max = 500) String avatarUrl,
        String bio
) {}
