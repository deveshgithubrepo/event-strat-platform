package com.events.platform.exhibitor.controller;

import com.events.platform.common.response.ApiResponse;
import com.events.platform.exhibitor.dto.ExhibitorDtos;
import com.events.platform.exhibitor.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/intent")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<ExhibitorDtos.PaymentView> intent(@RequestBody IntentRequest req) {
        return ApiResponse.ok(ExhibitorDtos.PaymentView.from(paymentService.createIntent(req.bookingId())),
                "Payment intent created");
    }

    @PostMapping("/{id}/capture")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<ExhibitorDtos.PaymentView> capture(@PathVariable Long id) {
        return ApiResponse.ok(ExhibitorDtos.PaymentView.from(paymentService.capture(id)),
                "Payment captured");
    }

    @PostMapping("/{id}/fail")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<ExhibitorDtos.PaymentView> fail(@PathVariable Long id) {
        return ApiResponse.ok(ExhibitorDtos.PaymentView.from(paymentService.fail(id)),
                "Payment marked failed");
    }

    @GetMapping("/booking/{bookingId}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<ExhibitorDtos.PaymentView>> listForBooking(@PathVariable Long bookingId) {
        return ApiResponse.ok(paymentService.listForBooking(bookingId).stream()
                .map(ExhibitorDtos.PaymentView::from).toList());
    }

    public record IntentRequest(Long bookingId) {}
}
