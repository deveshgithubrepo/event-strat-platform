package com.events.platform.form.dto;

import com.events.platform.form.entity.FormSubmission;
import lombok.Builder;

import java.time.Instant;
import java.util.Map;

@Builder
public record SubmissionDto(
        Long id,
        Long formId,
        Long submitterUserId,
        Map<String, Object> data,
        String ipAddress,
        Instant submittedAt
) {
    public static SubmissionDto from(FormSubmission s) {
        return SubmissionDto.builder()
                .id(s.getId())
                .formId(s.getForm() == null ? null : s.getForm().getId())
                .submitterUserId(s.getSubmitter() == null ? null : s.getSubmitter().getId())
                .data(s.getData())
                .ipAddress(s.getIpAddress())
                .submittedAt(s.getSubmittedAt())
                .build();
    }
}
