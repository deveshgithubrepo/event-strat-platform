package com.events.platform.common.notification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    Page<Notification> findByOrganizationId(Long organizationId, Pageable pageable);
    Page<Notification> findByRecipient(String recipient, Pageable pageable);
}
