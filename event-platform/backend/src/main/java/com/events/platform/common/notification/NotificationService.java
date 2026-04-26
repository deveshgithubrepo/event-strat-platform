package com.events.platform.common.notification;

import com.events.platform.user.entity.Organization;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Mock notification system. Persists each "send" to the notifications table
 * and logs the dispatch. In production, swap the body of {@link #dispatch}
 * for a real provider (SendGrid / Twilio / SNS / FCM, etc.).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository repository;

    @Transactional
    public Notification send(Organization org,
                             Notification.Channel channel,
                             String recipient,
                             String subject,
                             String body,
                             String relatedType,
                             String relatedId) {
        Notification note = Notification.builder()
                .organization(org)
                .channel(channel)
                .recipient(recipient)
                .subject(subject)
                .body(body)
                .relatedType(relatedType)
                .relatedId(relatedId)
                .status(Notification.Status.QUEUED)
                .build();
        note = repository.save(note);
        return dispatch(note);
    }

    @Transactional
    public Notification dispatch(Notification note) {
        try {
            // Mock provider: log + flip status to SENT
            log.info("[mock-notify] {} -> {} | subject='{}' related={}/{}",
                    note.getChannel(), note.getRecipient(), note.getSubject(),
                    note.getRelatedType(), note.getRelatedId());
            note.setStatus(Notification.Status.SENT);
            note.setSentAt(Instant.now());
        } catch (Exception ex) {
            log.warn("Notification dispatch failed: {}", ex.getMessage());
            note.setStatus(Notification.Status.FAILED);
        }
        return note;
    }

    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<Notification> list(Long organizationId,
                                                                    org.springframework.data.domain.Pageable pageable) {
        if (organizationId == null) return repository.findAll(pageable);
        return repository.findByOrganizationId(organizationId, pageable);
    }
}
