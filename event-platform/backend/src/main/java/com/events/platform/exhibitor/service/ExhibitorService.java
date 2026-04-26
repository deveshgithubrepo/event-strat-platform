package com.events.platform.exhibitor.service;

import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.exhibitor.dto.ExhibitorDtos;
import com.events.platform.exhibitor.entity.Exhibitor;
import com.events.platform.exhibitor.entity.ExhibitorStatus;
import com.events.platform.exhibitor.repository.ExhibitorRepository;
import com.events.platform.user.entity.Organization;
import com.events.platform.user.entity.User;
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
public class ExhibitorService {

    private final ExhibitorRepository exhibitorRepository;
    private final OrganizationRepository organizationRepository;

    @Transactional(readOnly = true)
    public Exhibitor getById(Long id) {
        return exhibitorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Exhibitor", id));
    }

    @Transactional
    public Exhibitor getOrCreateForUser(Long organizationId, User user, String defaultCompanyName, String defaultEmail) {
        return exhibitorRepository.findByUserId(user.getId()).orElseGet(() -> {
            Organization org = organizationRepository.findById(organizationId)
                    .orElseThrow(() -> new ResourceNotFoundException("Organization", organizationId));
            Exhibitor created = Exhibitor.builder()
                    .organization(org)
                    .user(user)
                    .companyName(defaultCompanyName)
                    .contactEmail(defaultEmail)
                    .status(ExhibitorStatus.PENDING)
                    .build();
            log.info("Auto-created exhibitor profile for user id={}", user.getId());
            return exhibitorRepository.save(created);
        });
    }

    @Transactional(readOnly = true)
    public Page<Exhibitor> list(Long organizationId, Pageable pageable) {
        if (organizationId == null) return exhibitorRepository.findAll(pageable);
        return exhibitorRepository.findByOrganizationId(organizationId, pageable);
    }

    @Transactional
    public Exhibitor create(Long organizationId, User owner, ExhibitorDtos.ExhibitorCreate req) {
        Organization org = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", organizationId));
        Exhibitor e = Exhibitor.builder()
                .organization(org)
                .user(owner)
                .companyName(req.companyName())
                .contactEmail(req.contactEmail())
                .contactPhone(req.contactPhone())
                .website(req.website())
                .logoUrl(req.logoUrl())
                .description(req.description())
                .status(ExhibitorStatus.PENDING)
                .build();
        return exhibitorRepository.save(e);
    }

    @Transactional
    public Exhibitor update(Long id, ExhibitorDtos.ExhibitorUpdate req) {
        Exhibitor e = getById(id);
        if (req.companyName() != null) e.setCompanyName(req.companyName());
        if (req.contactEmail() != null) e.setContactEmail(req.contactEmail());
        if (req.contactPhone() != null) e.setContactPhone(req.contactPhone());
        if (req.website() != null) e.setWebsite(req.website());
        if (req.logoUrl() != null) e.setLogoUrl(req.logoUrl());
        if (req.description() != null) e.setDescription(req.description());
        if (req.status() != null) e.setStatus(req.status());
        return e;
    }
}
