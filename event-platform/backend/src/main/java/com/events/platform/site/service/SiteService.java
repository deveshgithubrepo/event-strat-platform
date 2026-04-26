package com.events.platform.site.service;

import com.events.platform.common.exception.ConflictException;
import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.site.dto.SiteRequests;
import com.events.platform.site.entity.EventSite;
import com.events.platform.site.entity.SiteStatus;
import com.events.platform.site.repository.EventSiteRepository;
import com.events.platform.user.entity.Organization;
import com.events.platform.user.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class SiteService {

    private final EventSiteRepository siteRepository;
    private final OrganizationRepository organizationRepository;

    @Transactional(readOnly = true)
    public EventSite getById(Long id) {
        return siteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Site", id));
    }

    @Transactional(readOnly = true)
    public EventSite getBySlug(String slug) {
        return siteRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Site", slug));
    }

    @Transactional(readOnly = true)
    public EventSite getPublishedBySlug(String slug) {
        return siteRepository.findBySlugAndStatus(slug, SiteStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Published site", slug));
    }

    @Transactional(readOnly = true)
    public Page<EventSite> list(Long organizationId, Pageable pageable) {
        if (organizationId != null) {
            return siteRepository.findByOrganizationId(organizationId, pageable);
        }
        return siteRepository.findAll(pageable);
    }

    @Transactional
    public EventSite create(Long organizationId, SiteRequests.CreateSite req) {
        if (siteRepository.existsBySlug(req.slug())) {
            throw new ConflictException("Site slug already in use: " + req.slug());
        }
        Organization org = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", organizationId));

        EventSite site = EventSite.builder()
                .organization(org)
                .name(req.name())
                .slug(req.slug())
                .subdomain(req.subdomain())
                .description(req.description())
                .status(SiteStatus.DRAFT)
                .build();

        EventSite saved = siteRepository.save(site);
        log.info("Created site id={} slug={}", saved.getId(), saved.getSlug());
        return saved;
    }

    @Transactional
    public EventSite update(Long id, SiteRequests.UpdateSite req) {
        EventSite site = getById(id);
        if (req.name() != null) site.setName(req.name());
        if (req.subdomain() != null) site.setSubdomain(req.subdomain().isBlank() ? null : req.subdomain());
        if (req.description() != null) site.setDescription(req.description());
        if (req.primaryColor() != null) site.setPrimaryColor(req.primaryColor());
        if (req.secondaryColor() != null) site.setSecondaryColor(req.secondaryColor());
        if (req.logoUrl() != null) site.setLogoUrl(req.logoUrl().isBlank() ? null : req.logoUrl());
        if (req.faviconUrl() != null) site.setFaviconUrl(req.faviconUrl().isBlank() ? null : req.faviconUrl());
        if (req.theme() != null) site.setTheme(req.theme());
        return site;
    }

    @Transactional
    public EventSite publish(Long id) {
        EventSite site = getById(id);
        site.setStatus(SiteStatus.PUBLISHED);
        site.setPublishedAt(Instant.now());
        log.info("Published site id={} slug={}", site.getId(), site.getSlug());
        return site;
    }

    @Transactional
    public EventSite unpublish(Long id) {
        EventSite site = getById(id);
        site.setStatus(SiteStatus.DRAFT);
        log.info("Unpublished site id={} slug={}", site.getId(), site.getSlug());
        return site;
    }

    @Transactional
    public void delete(Long id) {
        EventSite site = getById(id);
        siteRepository.delete(site);
    }
}
