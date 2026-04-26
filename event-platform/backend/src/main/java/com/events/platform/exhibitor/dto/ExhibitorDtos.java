package com.events.platform.exhibitor.dto;

import com.events.platform.exhibitor.entity.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class ExhibitorDtos {
    private ExhibitorDtos() {}

    @Builder
    public record ExhibitorView(
            Long id, Long organizationId, Long userId,
            String companyName, String contactEmail, String contactPhone,
            String website, String logoUrl, String description,
            ExhibitorStatus status, Instant createdAt, Instant updatedAt
    ) {
        public static ExhibitorView from(Exhibitor e) {
            return ExhibitorView.builder()
                    .id(e.getId())
                    .organizationId(e.getOrganization() == null ? null : e.getOrganization().getId())
                    .userId(e.getUser() == null ? null : e.getUser().getId())
                    .companyName(e.getCompanyName())
                    .contactEmail(e.getContactEmail())
                    .contactPhone(e.getContactPhone())
                    .website(e.getWebsite())
                    .logoUrl(e.getLogoUrl())
                    .description(e.getDescription())
                    .status(e.getStatus())
                    .createdAt(e.getCreatedAt())
                    .updatedAt(e.getUpdatedAt())
                    .build();
        }
    }

    public record ExhibitorCreate(
            @NotBlank @Size(max = 255) String companyName,
            @Email @NotBlank @Size(max = 255) String contactEmail,
            @Size(max = 40) String contactPhone,
            @Size(max = 500) String website,
            @Size(max = 1000) String logoUrl,
            String description
    ) {}

    public record ExhibitorUpdate(
            @Size(max = 255) String companyName,
            @Email @Size(max = 255) String contactEmail,
            @Size(max = 40) String contactPhone,
            @Size(max = 500) String website,
            @Size(max = 1000) String logoUrl,
            String description,
            ExhibitorStatus status
    ) {}

    @Builder
    public record BoothView(
            Long id, String code, String zone, BigDecimal sizeSqm,
            long priceCents, String currency, BoothStatus status
    ) {
        public static BoothView from(Booth b) {
            return BoothView.builder()
                    .id(b.getId()).code(b.getCode()).zone(b.getZone())
                    .sizeSqm(b.getSizeSqm()).priceCents(b.getPriceCents())
                    .currency(b.getCurrency()).status(b.getStatus())
                    .build();
        }
    }

    public record BoothCreate(
            @NotBlank @Size(max = 40) String code,
            @Size(max = 80) String zone,
            BigDecimal sizeSqm,
            long priceCents,
            @Size(max = 8) String currency
    ) {}

    @Builder
    public record BookingView(
            Long id, Long boothId, String boothCode, Long exhibitorId,
            String companyName, BookingStatus status, String notes,
            long priceCents, String currency, Instant createdAt
    ) {
        public static BookingView from(BoothBooking b) {
            return BookingView.builder()
                    .id(b.getId())
                    .boothId(b.getBooth().getId())
                    .boothCode(b.getBooth().getCode())
                    .exhibitorId(b.getExhibitor().getId())
                    .companyName(b.getExhibitor().getCompanyName())
                    .status(b.getStatus())
                    .notes(b.getNotes())
                    .priceCents(b.getBooth().getPriceCents())
                    .currency(b.getBooth().getCurrency())
                    .createdAt(b.getCreatedAt())
                    .build();
        }
    }

    public record BookingCreate(Long boothId, String notes) {}

    @Builder
    public record PaymentView(
            Long id, Long bookingId, long amountCents, String currency,
            PaymentStatus status, String provider, String providerRef,
            Instant capturedAt, Instant createdAt
    ) {
        public static PaymentView from(Payment p) {
            return PaymentView.builder()
                    .id(p.getId()).bookingId(p.getBooking().getId())
                    .amountCents(p.getAmountCents()).currency(p.getCurrency())
                    .status(p.getStatus()).provider(p.getProvider())
                    .providerRef(p.getProviderRef()).capturedAt(p.getCapturedAt())
                    .createdAt(p.getCreatedAt())
                    .build();
        }
    }

    @Builder
    public record DocumentView(
            Long id, Long exhibitorId, String name, String url,
            String docType, DocumentStatus status, String notes, Instant uploadedAt
    ) {
        public static DocumentView from(ExhibitorDocument d) {
            return DocumentView.builder()
                    .id(d.getId()).exhibitorId(d.getExhibitor().getId())
                    .name(d.getName()).url(d.getUrl())
                    .docType(d.getDocType()).status(d.getStatus())
                    .notes(d.getNotes()).uploadedAt(d.getUploadedAt())
                    .build();
        }
    }

    public record DocumentCreate(
            @NotBlank @Size(max = 255) String name,
            @NotBlank @Size(max = 1000) String url,
            @Size(max = 40) String docType
    ) {}

    public record DocumentReview(
            DocumentStatus status,
            String notes
    ) {}

    @Builder
    public record PassView(
            Long id, Long exhibitorId, String holderName, String holderEmail,
            String role, String qrToken, LocalDate validFrom, LocalDate validTo,
            boolean revoked, String qrImageUrl
    ) {
        public static PassView from(ExhibitorPass p) {
            return PassView.builder()
                    .id(p.getId()).exhibitorId(p.getExhibitor().getId())
                    .holderName(p.getHolderName()).holderEmail(p.getHolderEmail())
                    .role(p.getRole()).qrToken(p.getQrToken())
                    .validFrom(p.getValidFrom()).validTo(p.getValidTo())
                    .revoked(p.isRevoked())
                    .qrImageUrl("https://api.qrserver.com/v1/create-qr-code/?size=240x240&data=" + p.getQrToken())
                    .build();
        }
    }

    public record PassCreate(
            @NotBlank @Size(max = 255) String holderName,
            @Email @Size(max = 255) String holderEmail,
            @Size(max = 40) String role,
            LocalDate validFrom,
            LocalDate validTo
    ) {}
}
