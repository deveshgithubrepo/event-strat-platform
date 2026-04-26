package com.events.platform.travel.dto;

import com.events.platform.travel.entity.TravelRequest;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;

import java.time.Instant;

public final class TravelDtos {
    private TravelDtos() {}

    @Builder
    public record View(
            Long id, Long userId, String userName, String userEmail,
            TravelRequest.Type type, String origin, String destination,
            Instant departAt, Instant returnAt, TravelRequest.Status status,
            String confirmationRef, Long costCents, String currency,
            String notes, Instant requestedAt, Instant approvedAt, String approvedByName
    ) {
        public static View from(TravelRequest t) {
            return View.builder()
                    .id(t.getId())
                    .userId(t.getUser().getId())
                    .userName(t.getUser().fullName())
                    .userEmail(t.getUser().getEmail())
                    .type(t.getType()).origin(t.getOrigin()).destination(t.getDestination())
                    .departAt(t.getDepartAt()).returnAt(t.getReturnAt())
                    .status(t.getStatus())
                    .confirmationRef(t.getConfirmationRef())
                    .costCents(t.getCostCents()).currency(t.getCurrency())
                    .notes(t.getNotes())
                    .requestedAt(t.getRequestedAt()).approvedAt(t.getApprovedAt())
                    .approvedByName(t.getApprovedBy() == null ? null : t.getApprovedBy().fullName())
                    .build();
        }
    }

    public record Create(
            @NotNull TravelRequest.Type type,
            @Size(max = 255) String origin,
            @Size(max = 255) String destination,
            Instant departAt,
            Instant returnAt,
            String notes
    ) {}

    public record Decision(@NotNull TravelRequest.Status status, String notes) {}

    public record BookingDetails(
            @Size(max = 120) String confirmationRef,
            Long costCents,
            @Size(max = 8) String currency
    ) {}
}
