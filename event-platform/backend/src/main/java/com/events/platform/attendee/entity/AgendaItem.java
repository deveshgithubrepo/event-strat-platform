package com.events.platform.attendee.entity;

import com.events.platform.conference.entity.Session;
import com.events.platform.user.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "agenda_items", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "session_id"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AgendaItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private Session session;

    @Column(name = "bookmarked_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant bookmarkedAt = Instant.now();

    @Column(name = "reminder_at")
    private Instant reminderAt;

    @Column(nullable = false)
    @Builder.Default
    private boolean attended = false;
}
