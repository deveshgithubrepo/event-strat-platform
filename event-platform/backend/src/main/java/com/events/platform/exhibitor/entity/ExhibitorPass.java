package com.events.platform.exhibitor.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "exhibitor_passes")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ExhibitorPass {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exhibitor_id", nullable = false)
    private Exhibitor exhibitor;

    @Column(name = "holder_name", nullable = false, length = 255)
    private String holderName;

    @Column(name = "holder_email", length = 255)
    private String holderEmail;

    @Column(nullable = false, length = 40)
    @Builder.Default
    private String role = "STAFF";

    @Column(name = "qr_token", nullable = false, unique = true, length = 120)
    private String qrToken;

    @Column(name = "valid_from")
    private LocalDate validFrom;

    @Column(name = "valid_to")
    private LocalDate validTo;

    @Column(nullable = false)
    @Builder.Default
    private boolean revoked = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();
}
