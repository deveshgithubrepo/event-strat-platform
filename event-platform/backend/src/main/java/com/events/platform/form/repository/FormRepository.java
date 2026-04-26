package com.events.platform.form.repository;

import com.events.platform.form.entity.Form;
import com.events.platform.form.entity.FormStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FormRepository extends JpaRepository<Form, Long> {
    Optional<Form> findBySlug(String slug);
    Optional<Form> findBySlugAndStatus(String slug, FormStatus status);
    boolean existsBySlug(String slug);
    Page<Form> findByOrganizationId(Long organizationId, Pageable pageable);
}
