package com.events.platform.seating.entity;

import com.events.platform.user.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "seats", uniqueConstraints = @UniqueConstraint(columnNames = {"zone_id", "code"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Seat {

    public enum Status { AVAILABLE, HELD, ASSIGNED, CHECKED_IN, BLOCKED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "zone_id", nullable = false)
    private Zone zone;

    @Column(nullable = false, length = 40)
    private String code;

    @Column(name = "row_label", length = 20)
    private String rowLabel;

    @Column(name = "seat_number", length = 20)
    private String seatNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private Status status = Status.AVAILABLE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_user_id")
    private User assignedUser;

    @Column(name = "assigned_at")
    private Instant assignedAt;

    @Column(name = "checked_in_at")
    private Instant checkedInAt;

    @Column(columnDefinition = "TEXT")
    private String notes;
}
