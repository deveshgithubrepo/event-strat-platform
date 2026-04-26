package com.events.platform.user.dto;

import com.events.platform.user.entity.User;
import lombok.Builder;

import java.time.Instant;
import java.util.Set;
import java.util.stream.Collectors;

@Builder
public record UserDto(
        Long id,
        String email,
        String firstName,
        String lastName,
        String phone,
        String avatarUrl,
        String bio,
        boolean enabled,
        boolean emailVerified,
        Long organizationId,
        String organizationName,
        Set<String> roles,
        Instant lastLoginAt,
        Instant createdAt
) {
    public static UserDto from(User user) {
        return UserDto.builder()
                .id(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .phone(user.getPhone())
                .avatarUrl(user.getAvatarUrl())
                .bio(user.getBio())
                .enabled(user.isEnabled())
                .emailVerified(user.isEmailVerified())
                .organizationId(user.getOrganization() == null ? null : user.getOrganization().getId())
                .organizationName(user.getOrganization() == null ? null : user.getOrganization().getName())
                .roles(user.getRoles().stream().map(r -> r.getName().name()).collect(Collectors.toUnmodifiableSet()))
                .lastLoginAt(user.getLastLoginAt())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
