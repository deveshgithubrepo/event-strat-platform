package com.events.platform.form.repository;

import com.events.platform.form.entity.FormSubmission;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;

@Repository
public interface FormSubmissionRepository extends JpaRepository<FormSubmission, Long> {
    Page<FormSubmission> findByFormId(Long formId, Pageable pageable);
    long countByFormId(Long formId);
    long countByFormIdAndSubmittedAtAfter(Long formId, Instant after);
}
