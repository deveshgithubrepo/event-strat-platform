package com.events.platform.common.audit;

import lombok.Builder;

import java.time.Instant;

@Builder
public record AuditEvent(
        Long id,
        Long userId,
        Long organizationId,
        String action,
        String entityType,
        String entityId,
        String ipAddress,
        Instant createdAt
) {
    public static AuditEvent from(AuditLog log) {
        return AuditEvent.builder()
                .id(log.getId())
                .userId(log.getUserId())
                .organizationId(log.getOrganizationId())
                .action(log.getAction())
                .entityType(log.getEntityType())
                .entityId(log.getEntityId())
                .ipAddress(log.getIpAddress())
                .createdAt(log.getCreatedAt())
                .build();
    }
}
