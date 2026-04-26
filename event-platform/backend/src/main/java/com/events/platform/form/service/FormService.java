package com.events.platform.form.service;

import com.events.platform.common.exception.ConflictException;
import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.form.dto.FormRequests;
import com.events.platform.form.entity.Form;
import com.events.platform.form.entity.FormStatus;
import com.events.platform.form.repository.FormRepository;
import com.events.platform.site.repository.EventSiteRepository;
import com.events.platform.user.entity.Organization;
import com.events.platform.user.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class FormService {

    private final FormRepository formRepository;
    private final OrganizationRepository organizationRepository;
    private final EventSiteRepository eventSiteRepository;

    @Transactional(readOnly = true)
    public Form getById(Long id) {
        return formRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Form", id));
    }

    @Transactional(readOnly = true)
    public Form getBySlug(String slug) {
        return formRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Form", slug));
    }

    @Transactional(readOnly = true)
    public Form getPublishedBySlug(String slug) {
        return formRepository.findBySlugAndStatus(slug, FormStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Published form", slug));
    }

    @Transactional(readOnly = true)
    public Page<Form> list(Long organizationId, Pageable pageable) {
        if (organizationId == null) return formRepository.findAll(pageable);
        return formRepository.findByOrganizationId(organizationId, pageable);
    }

    @Transactional
    public Form create(Long organizationId, FormRequests.CreateForm req) {
        if (formRepository.existsBySlug(req.slug())) {
            throw new ConflictException("Form slug already in use: " + req.slug());
        }
        Organization org = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", organizationId));

        Form form = Form.builder()
                .organization(org)
                .name(req.name())
                .slug(req.slug())
                .description(req.description())
                .multiStep(Boolean.TRUE.equals(req.multiStep()))
                .status(FormStatus.DRAFT)
                .successMessage(req.successMessage() == null
                        ? "Thank you for your submission."
                        : req.successMessage())
                .build();

        if (req.siteId() != null) {
            form.setSite(eventSiteRepository.findById(req.siteId())
                    .orElseThrow(() -> new ResourceNotFoundException("Site", req.siteId())));
        }

        Form saved = formRepository.save(form);
        log.info("Created form id={} slug={}", saved.getId(), saved.getSlug());
        return saved;
    }

    @Transactional
    public Form update(Long id, FormRequests.UpdateForm req) {
        Form form = getById(id);
        if (req.name() != null) form.setName(req.name());
        if (req.description() != null) form.setDescription(req.description());
        if (req.multiStep() != null) form.setMultiStep(req.multiStep());
        if (req.successMessage() != null) form.setSuccessMessage(req.successMessage());
        if (req.siteId() != null) {
            form.setSite(eventSiteRepository.findById(req.siteId())
                    .orElseThrow(() -> new ResourceNotFoundException("Site", req.siteId())));
        }
        return form;
    }

    @Transactional
    public Form publish(Long id) {
        Form form = getById(id);
        form.setStatus(FormStatus.PUBLISHED);
        log.info("Published form id={} slug={}", form.getId(), form.getSlug());
        return form;
    }

    @Transactional
    public Form unpublish(Long id) {
        Form form = getById(id);
        form.setStatus(FormStatus.DRAFT);
        return form;
    }

    @Transactional
    public void delete(Long id) {
        formRepository.delete(getById(id));
    }
}
