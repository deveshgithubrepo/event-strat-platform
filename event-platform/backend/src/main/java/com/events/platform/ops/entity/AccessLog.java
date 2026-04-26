package com.events.platform.ops.entity;

import com.events.platform.user.entity.Organization;
import com.events.platform.user.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "access_logs")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AccessLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id")
    private Organization organization;

    @Column(name = "qr_token", nullable = false, length = 120)
    private String qrToken;

    @Column(name = "holder_name", length = 255)
    private String holderName;

    @Column(name = "holder_role", length = 40)
    private String holderRole;

    @Column(length = 120)
    private String gate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "scanned_by")
    private User scannedBy;

    @Column(nullable = false)
    private boolean granted;

    @Column(length = 255)
    private String reason;

    @Column(name = "scanned_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant scannedAt = Instant.now();
}
