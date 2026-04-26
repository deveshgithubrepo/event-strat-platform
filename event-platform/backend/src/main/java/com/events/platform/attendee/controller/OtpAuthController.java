package com.events.platform.attendee.controller;

import com.events.platform.attendee.dto.AttendeeDtos;
import com.events.platform.attendee.service.OtpService;
import com.events.platform.auth.dto.AuthResponse;
import com.events.platform.common.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth/otp")
@RequiredArgsConstructor
public class OtpAuthController {

    private final OtpService otpService;

    @PostMapping("/request")
    public ApiResponse<Void> request(@Valid @RequestBody AttendeeDtos.OtpRequest req) {
        otpService.requestCode(req.email());
        // Always return a generic message — don't leak whether the email exists
        return ApiResponse.message("If the email is valid, a code has been sent.");
    }

    @PostMapping("/verify")
    public ApiResponse<AuthResponse> verify(@Valid @RequestBody AttendeeDtos.OtpVerify req) {
        return ApiResponse.ok(otpService.verifyCode(req.email(), req.code()), "Signed in");
    }
}
