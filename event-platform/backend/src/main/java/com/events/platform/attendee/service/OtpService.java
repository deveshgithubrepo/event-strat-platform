package com.events.platform.attendee.service;

import com.events.platform.attendee.entity.OtpCode;
import com.events.platform.attendee.repository.OtpCodeRepository;
import com.events.platform.auth.dto.AuthResponse;
import com.events.platform.auth.jwt.JwtProperties;
import com.events.platform.auth.jwt.JwtService;
import com.events.platform.auth.entity.RefreshToken;
import com.events.platform.auth.repository.RefreshTokenRepository;
import com.events.platform.common.exception.BadRequestException;
import com.events.platform.common.exception.UnauthorizedException;
import com.events.platform.common.notification.Notification;
import com.events.platform.common.notification.NotificationService;
import com.events.platform.user.dto.UserDto;
import com.events.platform.user.entity.Role;
import com.events.platform.user.entity.RoleType;
import com.events.platform.user.entity.User;
import com.events.platform.user.repository.OrganizationRepository;
import com.events.platform.user.repository.RoleRepository;
import com.events.platform.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OtpService {

    private static final SecureRandom RNG = new SecureRandom();
    private static final int CODE_TTL_MINUTES = 10;
    private static final int MAX_ATTEMPTS = 5;

    private final OtpCodeRepository otpRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final OrganizationRepository organizationRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final NotificationService notificationService;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public void requestCode(String rawEmail) {
        String email = rawEmail.trim().toLowerCase();
        String code = "%06d".formatted(RNG.nextInt(1_000_000));
        OtpCode otp = OtpCode.builder()
                .email(email)
                .code(code)
                .purpose(OtpCode.Purpose.LOGIN)
                .expiresAt(Instant.now().plus(CODE_TTL_MINUTES, ChronoUnit.MINUTES))
                .used(false)
                .attempts(0)
                .build();
        otpRepository.save(otp);

        notificationService.send(null, Notification.Channel.EMAIL, email,
                "Your sign-in code",
                "Your one-time code is " + code + ". It expires in " + CODE_TTL_MINUTES + " minutes.",
                "OtpCode", String.valueOf(otp.getId()));

        log.info("OTP issued for {} (id={})", email, otp.getId());
    }

    @Transactional
    public AuthResponse verifyCode(String rawEmail, String code) {
        String email = rawEmail.trim().toLowerCase();
        OtpCode otp = otpRepository
                .findFirstByEmailAndUsedFalseAndPurposeOrderByCreatedAtDesc(email, OtpCode.Purpose.LOGIN)
                .orElseThrow(() -> new UnauthorizedException("No active code for this email"));

        if (otp.isExpired()) throw new UnauthorizedException("Code has expired");
        if (otp.getAttempts() >= MAX_ATTEMPTS) throw new UnauthorizedException("Too many attempts; request a new code");

        otp.setAttempts(otp.getAttempts() + 1);
        if (!otp.getCode().equals(code.trim())) {
            throw new UnauthorizedException("Incorrect code");
        }
        otp.setUsed(true);

        User user = findOrCreateAttendee(email);
        if (!user.isEnabled()) throw new UnauthorizedException("Account is disabled");
        user.setLastLoginAt(Instant.now());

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

    private User findOrCreateAttendee(String email) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            Role attendee = roleRepository.findByName(RoleType.ATTENDEE)
                    .orElseThrow(() -> new BadRequestException("ATTENDEE role missing"));
            // Default org = the platform org (id 1) — kept simple for the foundation
            var org = organizationRepository.findBySlug("platform").orElse(null);
            Set<Role> roles = new HashSet<>();
            roles.add(attendee);

            User u = User.builder()
                    .email(email)
                    .passwordHash(passwordEncoder.encode(UUID.randomUUID().toString()))
                    .firstName(null).lastName(null)
                    .organization(org)
                    .enabled(true)
                    .emailVerified(true)
                    .roles(roles)
                    .build();
            User saved = userRepository.save(u);
            log.info("Auto-created attendee user via OTP id={} email={}", saved.getId(), email);
            return saved;
        });
    }
}
