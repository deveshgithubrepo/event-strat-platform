package com.events.platform.form.service;

import com.events.platform.common.exception.BadRequestException;
import com.events.platform.common.exception.ConflictException;
import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.form.dto.FormRequests;
import com.events.platform.form.entity.Form;
import com.events.platform.form.entity.FormField;
import com.events.platform.form.repository.FormFieldRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class FieldService {

    private final FormFieldRepository fieldRepository;
    private final FormService formService;

    @Transactional(readOnly = true)
    public List<FormField> listForForm(Long formId) {
        return fieldRepository.findByFormIdOrderByStepAscOrdAsc(formId);
    }

    @Transactional(readOnly = true)
    public FormField getById(Long id) {
        return fieldRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Field", id));
    }

    @Transactional
    public FormField create(Long formId, FormRequests.CreateField req) {
        Form form = formService.getById(formId);
        if (fieldRepository.existsByFormIdAndFieldKey(formId, req.fieldKey())) {
            throw new ConflictException("Field key already exists in form: " + req.fieldKey());
        }
        int step = req.step() == null ? 1 : Math.max(1, req.step());
        int nextOrd = (int) listForForm(formId).stream().filter(f -> f.getStep() == step).count();

        FormField field = FormField.builder()
                .form(form)
                .step(step)
                .ord(nextOrd)
                .type(req.type())
                .fieldKey(req.fieldKey())
                .label(req.label())
                .placeholder(req.placeholder())
                .helpText(req.helpText())
                .required(Boolean.TRUE.equals(req.required()))
                .options(req.options() == null ? new ArrayList<>() : req.options())
                .validation(req.validation() == null ? new HashMap<>() : req.validation())
                .conditional(req.conditional())
                .build();

        FormField saved = fieldRepository.save(field);
        log.info("Created field id={} form={} key={}", saved.getId(), formId, saved.getFieldKey());
        return saved;
    }

    @Transactional
    public FormField update(Long id, FormRequests.UpdateField req) {
        FormField field = getById(id);
        if (req.type() != null) field.setType(req.type());
        if (req.label() != null) field.setLabel(req.label());
        if (req.placeholder() != null) field.setPlaceholder(req.placeholder());
        if (req.helpText() != null) field.setHelpText(req.helpText());
        if (req.required() != null) field.setRequired(req.required());
        if (req.step() != null) field.setStep(Math.max(1, req.step()));
        if (req.options() != null) field.setOptions(req.options());
        if (req.validation() != null) field.setValidation(req.validation());
        if (req.conditional() != null) field.setConditional(req.conditional());
        return field;
    }

    @Transactional
    public void delete(Long id) {
        fieldRepository.delete(getById(id));
    }

    @Transactional
    public void reorder(Long formId, List<Long> fieldIds) {
        List<FormField> fields = listForForm(formId);
        if (fields.size() != fieldIds.size()) {
            throw new BadRequestException("Reorder list must contain every field in the form.");
        }
        var byId = fields.stream().collect(Collectors.toMap(FormField::getId, f -> f));
        for (int i = 0; i < fieldIds.size(); i++) {
            FormField f = byId.get(fieldIds.get(i));
            if (f == null) throw new BadRequestException("Unknown field id: " + fieldIds.get(i));
            f.setOrd(i);
        }
    }
}
