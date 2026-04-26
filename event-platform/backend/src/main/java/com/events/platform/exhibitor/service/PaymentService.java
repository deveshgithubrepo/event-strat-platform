package com.events.platform.exhibitor.service;

import com.events.platform.common.exception.BadRequestException;
import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.exhibitor.entity.*;
import com.events.platform.exhibitor.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Mock payment service. In production this would talk to a real PSP (Stripe / Adyen / etc).
 * Here we just generate a fake provider reference and let the caller flip status to CAPTURED.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BoothService boothService;

    @Transactional
    public Payment createIntent(Long bookingId) {
        BoothBooking booking = boothService.getBooking(bookingId);
        if (booking.getStatus() == BookingStatus.PAID) {
            throw new BadRequestException("Booking already paid");
        }
        Payment payment = Payment.builder()
                .booking(booking)
                .amountCents(booking.getBooth().getPriceCents())
                .currency(booking.getBooth().getCurrency())
                .status(PaymentStatus.INITIATED)
                .provider("mock")
                .providerRef("mock_" + UUID.randomUUID())
                .build();
        return paymentRepository.save(payment);
    }

    @Transactional
    public Payment capture(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", paymentId));
        if (payment.getStatus() != PaymentStatus.INITIATED) {
            throw new BadRequestException("Payment cannot be captured from status " + payment.getStatus());
        }
        payment.setStatus(PaymentStatus.CAPTURED);
        payment.setCapturedAt(Instant.now());

        BoothBooking booking = payment.getBooking();
        booking.setStatus(BookingStatus.PAID);
        booking.getBooth().setStatus(BoothStatus.PAID);

        log.info("Mock payment captured id={} booking={}", paymentId, booking.getId());
        return payment;
    }

    @Transactional
    public Payment fail(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", paymentId));
        payment.setStatus(PaymentStatus.FAILED);
        return payment;
    }

    @Transactional(readOnly = true)
    public List<Payment> listForBooking(Long bookingId) {
        return paymentRepository.findByBookingId(bookingId);
    }
}
