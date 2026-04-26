package com.events.platform.form.service;

import com.events.platform.common.audit.AuditLogService;
import com.events.platform.common.exception.BadRequestException;
import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.form.dto.FormAnalyticsDto;
import com.events.platform.form.entity.Form;
import com.events.platform.form.entity.FormField;
import com.events.platform.form.entity.FormStatus;
import com.events.platform.form.entity.FormSubmission;
import com.events.platform.form.repository.FormFieldRepository;
import com.events.platform.form.repository.FormSubmissionRepository;
import com.events.platform.user.entity.User;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubmissionService {

    private final FormSubmissionRepository submissionRepository;
    private final FormFieldRepository fieldRepository;
    private final FormService formService;
    private final FormValidator validator;
    private final AuditLogService auditLogService;

    @Transactional
    public FormSubmission submit(String slug, Map<String, Object> data, User submitter, HttpServletRequest request) {
        Form form = formService.getPublishedBySlug(slug);
        if (form.getStatus() != FormStatus.PUBLISHED) {
            throw new BadRequestException("Form is not currently accepting submissions");
        }

        List<FormField> fields = fieldRepository.findByFormIdOrderByStepAscOrdAsc(form.getId());
        validator.validate(fields, data);

        FormSubmission submission = FormSubmission.builder()
                .form(form)
                .submitter(submitter)
                .data(data)
                .ipAddress(extractIp(request))
                .userAgent(truncate(request.getHeader("User-Agent"), 512))
                .submittedAt(Instant.now())
                .build();

        FormSubmission saved = submissionRepository.save(submission);
        log.info("Form submitted form={} submission={}", form.getSlug(), saved.getId());
        auditLogService.record(submitter, "FORM_SUBMITTED", "Form", String.valueOf(form.getId()), null);
        return saved;
    }

    @Transactional(readOnly = true)
    public FormSubmission getById(Long id) {
        return submissionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Submission", id));
    }

    @Transactional(readOnly = true)
    public Page<FormSubmission> listForForm(Long formId, Pageable pageable) {
        return submissionRepository.findByFormId(formId, pageable);
    }

    @Transactional(readOnly = true)
    public FormAnalyticsDto analytics(Long formId) {
        Form form = formService.getById(formId);
        Instant now = Instant.now();
        return FormAnalyticsDto.builder()
                .formId(form.getId())
                .formSlug(form.getSlug())
                .totalSubmissions(submissionRepository.countByFormId(formId))
                .submissionsLast24h(submissionRepository.countByFormIdAndSubmittedAtAfter(formId, now.minus(1, ChronoUnit.DAYS)))
                .submissionsLast7d(submissionRepository.countByFormIdAndSubmittedAtAfter(formId, now.minus(7, ChronoUnit.DAYS)))
                .build();
    }

    private String extractIp(HttpServletRequest req) {
        if (req == null) return null;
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
