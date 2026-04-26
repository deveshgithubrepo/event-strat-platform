package com.events.platform.form.repository;

import com.events.platform.form.entity.FormField;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FormFieldRepository extends JpaRepository<FormField, Long> {
    List<FormField> findByFormIdOrderByStepAscOrdAsc(Long formId);
    boolean existsByFormIdAndFieldKey(Long formId, String fieldKey);
}
