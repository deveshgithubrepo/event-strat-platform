package com.events.platform.common.audit;

import com.events.platform.user.entity.User;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static com.events.platform.config.KafkaConfig.TOPIC_AUDIT_EVENTS;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Transactional
    public void record(User user, String action, String entityType, String entityId, String metadata) {
        HttpServletRequest req = currentRequest();
        AuditLog entry = AuditLog.builder()
                .userId(user == null ? null : user.getId())
                .organizationId(user == null || user.getOrganization() == null ? null : user.getOrganization().getId())
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .ipAddress(req == null ? null : extractIp(req))
                .userAgent(req == null ? null : truncate(req.getHeader("User-Agent"), 512))
                .metadata(metadata)
                .build();
        auditLogRepository.save(entry);
        publish(entry);
    }

    private void publish(AuditLog entry) {
        try {
            kafkaTemplate.send(TOPIC_AUDIT_EVENTS, entry.getAction(), AuditEvent.from(entry));
        } catch (Exception e) {
            // Never let audit/Kafka issues fail the calling transaction
            log.warn("Failed to publish audit event to Kafka: {}", e.getMessage());
        }
    }

    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            return attrs.getRequest();
        }
        return null;
    }

    private String extractIp(HttpServletRequest req) {
        String forwarded = req.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return req.getRemoteAddr();
    }

    private String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
