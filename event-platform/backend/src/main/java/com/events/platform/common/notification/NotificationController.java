package com.events.platform.common.notification;

import com.events.platform.common.pagination.PageRequestFactory;
import com.events.platform.common.response.ApiResponse;
import com.events.platform.common.response.PagedResponse;
import lombok.Builder;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService service;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<PagedResponse<View>> list(
            @RequestParam(required = false) Long organizationId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort
    ) {
        var pageable = PageRequestFactory.of(page, size, sort == null ? "createdAt,desc" : sort);
        return ApiResponse.ok(PagedResponse.of(service.list(organizationId, pageable), View::from));
    }

    @Builder
    public record View(
            Long id, String channel, String recipient, String subject, String status,
            String relatedType, String relatedId, Instant sentAt, Instant createdAt
    ) {
        public static View from(Notification n) {
            return View.builder()
                    .id(n.getId()).channel(n.getChannel().name())
                    .recipient(n.getRecipient()).subject(n.getSubject())
                    .status(n.getStatus().name())
                    .relatedType(n.getRelatedType()).relatedId(n.getRelatedId())
                    .sentAt(n.getSentAt()).createdAt(n.getCreatedAt())
                    .build();
        }
    }
}
