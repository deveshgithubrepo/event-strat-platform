package com.events.platform.auth.service;

import com.events.platform.auth.dto.AuthResponse;
import com.events.platform.auth.dto.LoginRequest;
import com.events.platform.auth.dto.SignupRequest;
import com.events.platform.auth.entity.RefreshToken;
import com.events.platform.auth.jwt.JwtProperties;
import com.events.platform.auth.jwt.JwtService;
import com.events.platform.auth.repository.RefreshTokenRepository;
import com.events.platform.common.audit.AuditLogService;
import com.events.platform.common.exception.BadRequestException;
import com.events.platform.common.exception.ConflictException;
import com.events.platform.common.exception.UnauthorizedException;
import com.events.platform.user.dto.UserDto;
import com.events.platform.user.entity.Organization;
import com.events.platform.user.entity.Role;
import com.events.platform.user.entity.RoleType;
import com.events.platform.user.entity.User;
import com.events.platform.user.repository.RoleRepository;
import com.events.platform.user.repository.UserRepository;
import com.events.platform.user.service.OrganizationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final OrganizationService organizationService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final AuditLogService auditLogService;

    @Transactional
    public AuthResponse signup(SignupRequest req) {
        if (userRepository.existsByEmailIgnoreCase(req.email())) {
            throw new ConflictException("Email already registered");
        }

        Organization org = null;
        if (req.organizationSlug() != null && !req.organizationSlug().isBlank()) {
            org = organizationService.createOrFindBySlug(
                    req.organizationSlug(),
                    req.organizationSlug().toLowerCase()
            );
        }

        Set<RoleType> requested = (req.roles() == null || req.roles().isEmpty())
                ? Set.of(RoleType.ATTENDEE)
                : new HashSet<>(req.roles());

        if (requested.contains(RoleType.ADMIN)) {
            throw new BadRequestException("ADMIN role cannot be self-assigned");
        }

        Set<Role> roles = new HashSet<>();
        for (RoleType rt : requested) {
            roles.add(roleRepository.findByName(rt)
                    .orElseThrow(() -> new BadRequestException("Unknown role: " + rt)));
        }

        User user = User.builder()
                .email(req.email().toLowerCase())
                .passwordHash(passwordEncoder.encode(req.password()))
                .firstName(req.firstName())
                .lastName(req.lastName())
                .organization(org)
                .enabled(true)
                .emailVerified(false)
                .roles(roles)
                .build();

        user = userRepository.save(user);
        log.info("User signed up id={} email={}", user.getId(), user.getEmail());
        auditLogService.record(user, "USER_SIGNUP", "User", String.valueOf(user.getId()), null);

        return buildAuthResponse(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        User user = userRepository.findByEmailIgnoreCase(req.email())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!user.isEnabled()) {
            throw new UnauthorizedException("Account is disabled");
        }

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            auditLogService.record(user, "LOGIN_FAILED", "User", String.valueOf(user.getId()), null);
            throw new BadCredentialsException("Invalid email or password");
        }

        user.setLastLoginAt(Instant.now());
        log.info("User logged in id={} email={}", user.getId(), user.getEmail());
        auditLogService.record(user, "LOGIN_SUCCESS", "User", String.valueOf(user.getId()), null);

        return buildAuthResponse(user);
    }

    @Transactional
    public AuthResponse refresh(String refreshToken) {
        RefreshToken stored = refreshTokenRepository.findByToken(refreshToken)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        if (stored.isRevoked() || stored.isExpired()) {
            throw new UnauthorizedException("Refresh token is no longer valid");
        }

        // Rotate: revoke the used token and issue a new one
        stored.setRevoked(true);
        User user = stored.getUser();
        if (!user.isEnabled()) {
            throw new UnauthorizedException("Account is disabled");
        }
        return buildAuthResponse(user);
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshTokenRepository.findByToken(refreshToken).ifPresent(rt -> rt.setRevoked(true));
    }

    @Transactional
    public void logoutAll(Long userId) {
        int n = refreshTokenRepository.revokeAllForUser(userId);
        log.info("Revoked {} refresh tokens for user id={}", n, userId);
    }

    private AuthResponse buildAuthResponse(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        RefreshToken refresh = RefreshToken.builder()
                .user(user)
                .token(UUID.randomUUID().toString() + "." + UUID.randomUUID())
                .expiresAt(Instant.now().plusMillis(jwtProperties.getRefreshExpirationMs()))
                .revoked(false)
                .build();
        refresh = refreshTokenRepository.save(refresh);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refresh.getToken())
                .tokenType("Bearer")
                .expiresInSeconds(jwtProperties.getAccessExpirationMs() / 1000)
                .user(UserDto.from(user))
                .build();
    }
}
