package com.events.platform.site.entity;

import com.events.platform.user.entity.Organization;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

@Entity
@Table(name = "event_sites")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventSite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(nullable = false, unique = true, length = 120)
    private String slug;

    @Column(unique = true, length = 120)
    private String subdomain;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "primary_color", length = 20)
    @Builder.Default
    private String primaryColor = "#2563eb";

    @Column(name = "secondary_color", length = 20)
    @Builder.Default
    private String secondaryColor = "#1e293b";

    @Column(name = "logo_url", length = 1000)
    private String logoUrl;

    @Column(name = "favicon_url", length = 1000)
    private String faviconUrl;

    @Column(nullable = false, length = 50)
    @Builder.Default
    private String theme = "default";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private SiteStatus status = SiteStatus.DRAFT;

    @Column(name = "published_at")
    private Instant publishedAt;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
