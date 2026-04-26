package com.events.platform.ops.dto;

import com.events.platform.ops.entity.AccessLog;
import com.events.platform.ops.entity.StaffTask;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;

import java.time.Instant;

public final class OpsDtos {
    private OpsDtos() {}

    @Builder
    public record TaskView(
            Long id, String title, String description,
            StaffTask.Category category, StaffTask.Status status, StaffTask.Priority priority,
            Long assigneeId, String assigneeName, String assigneeEmail,
            Long createdById, String createdByName, String location,
            Instant dueAt, Instant completedAt, String completionNotes,
            Instant createdAt, Instant updatedAt
    ) {
        public static TaskView from(StaffTask t) {
            return TaskView.builder()
                    .id(t.getId()).title(t.getTitle()).description(t.getDescription())
                    .category(t.getCategory()).status(t.getStatus()).priority(t.getPriority())
                    .assigneeId(t.getAssignee() == null ? null : t.getAssignee().getId())
                    .assigneeName(t.getAssignee() == null ? null : t.getAssignee().fullName())
                    .assigneeEmail(t.getAssignee() == null ? null : t.getAssignee().getEmail())
                    .createdById(t.getCreatedBy() == null ? null : t.getCreatedBy().getId())
                    .createdByName(t.getCreatedBy() == null ? null : t.getCreatedBy().fullName())
                    .location(t.getLocation())
                    .dueAt(t.getDueAt()).completedAt(t.getCompletedAt())
                    .completionNotes(t.getCompletionNotes())
                    .createdAt(t.getCreatedAt()).updatedAt(t.getUpdatedAt())
                    .build();
        }
    }

    public record TaskCreate(
            @NotBlank @Size(max = 255) String title,
            String description,
            StaffTask.Category category,
            StaffTask.Priority priority,
            Long assigneeId,
            @Size(max = 255) String location,
            Instant dueAt
    ) {}

    public record TaskUpdate(
            @Size(max = 255) String title,
            String description,
            StaffTask.Category category,
            StaffTask.Priority priority,
            StaffTask.Status status,
            Long assigneeId,
            @Size(max = 255) String location,
            Instant dueAt,
            String completionNotes
    ) {}

    public record AutoAssignRequest(
            @NotNull Long taskId
    ) {}

    @Builder
    public record AccessLogView(
            Long id, String qrToken, String holderName, String holderRole, String gate,
            Long scannedById, String scannedByName, boolean granted, String reason, Instant scannedAt
    ) {
        public static AccessLogView from(AccessLog l) {
            return AccessLogView.builder()
                    .id(l.getId()).qrToken(l.getQrToken())
                    .holderName(l.getHolderName()).holderRole(l.getHolderRole())
                    .gate(l.getGate())
                    .scannedById(l.getScannedBy() == null ? null : l.getScannedBy().getId())
                    .scannedByName(l.getScannedBy() == null ? null : l.getScannedBy().fullName())
                    .granted(l.isGranted()).reason(l.getReason())
                    .scannedAt(l.getScannedAt())
                    .build();
        }
    }

    public record ScanRequest(
            @NotBlank @Size(max = 120) String qrToken,
            @Size(max = 120) String gate
    ) {}

    public record ScanResult(boolean granted, String reason, AccessLogView log) {}

    @Builder
    public record TaskBoardSummary(long todo, long inProgress, long blocked, long done, long cancelled) {}
}
