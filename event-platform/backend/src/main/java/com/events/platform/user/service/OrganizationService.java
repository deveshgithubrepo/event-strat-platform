package com.events.platform.user.service;

import com.events.platform.common.exception.ConflictException;
import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.user.entity.Organization;
import com.events.platform.user.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrganizationService {

    private final OrganizationRepository organizationRepository;

    @Transactional(readOnly = true)
    public Organization getById(Long id) {
        return organizationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", id));
    }

    @Transactional(readOnly = true)
    public Organization getBySlug(String slug) {
        return organizationRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", slug));
    }

    @Transactional
    public Organization createOrFindBySlug(String name, String slug) {
        return organizationRepository.findBySlug(slug)
                .orElseGet(() -> {
                    Organization org = Organization.builder()
                            .name(name)
                            .slug(slug)
                            .active(true)
                            .build();
                    Organization saved = organizationRepository.save(org);
                    log.info("Organization created slug={} id={}", slug, saved.getId());
                    return saved;
                });
    }

    @Transactional
    public Organization create(String name, String slug, String description) {
        if (organizationRepository.existsBySlug(slug)) {
            throw new ConflictException("Organization with slug '%s' already exists".formatted(slug));
        }
        Organization org = Organization.builder()
                .name(name)
                .slug(slug)
                .description(description)
                .active(true)
                .build();
        return organizationRepository.save(org);
    }
}
