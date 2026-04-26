package com.events.platform.auth.dto;

import com.events.platform.user.entity.RoleType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record SignupRequest(
        @Email @NotBlank @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 100) String password,
        @Size(max = 120) String firstName,
        @Size(max = 120) String lastName,
        @Size(max = 120) String organizationSlug,
        Set<RoleType> roles
) {}
