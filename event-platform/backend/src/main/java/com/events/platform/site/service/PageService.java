package com.events.platform.site.service;

import com.events.platform.common.exception.BadRequestException;
import com.events.platform.common.exception.ConflictException;
import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.site.dto.PageRequests;
import com.events.platform.site.entity.EventSite;
import com.events.platform.site.entity.Page;
import com.events.platform.site.entity.SiteStatus;
import com.events.platform.site.repository.PageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PageService {

    private final PageRepository pageRepository;
    private final SiteService siteService;

    @Transactional(readOnly = true)
    public List<Page> listForSite(Long siteId) {
        return pageRepository.findBySiteIdOrderByOrdAsc(siteId);
    }

    @Transactional(readOnly = true)
    public Page getById(Long id) {
        return pageRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Page", id));
    }

    @Transactional(readOnly = true)
    public Page getBySiteAndSlug(Long siteId, String slug) {
        return pageRepository.findBySiteIdAndSlug(siteId, slug)
                .orElseThrow(() -> new ResourceNotFoundException("Page", slug));
    }

    @Transactional
    public Page create(Long siteId, PageRequests.CreatePage req) {
        EventSite site = siteService.getById(siteId);
        if (pageRepository.existsBySiteIdAndSlug(siteId, req.slug())) {
            throw new ConflictException("Page slug already exists in site: " + req.slug());
        }

        int nextOrd = pageRepository.findBySiteIdOrderByOrdAsc(siteId).size();
        boolean isHome = Boolean.TRUE.equals(req.home());

        if (isHome) {
            pageRepository.findBySiteIdAndHomeTrue(siteId).ifPresent(p -> p.setHome(false));
        }

        Page page = Page.builder()
                .site(site)
                .title(req.title())
                .slug(req.slug())
                .ord(nextOrd)
                .home(isHome)
                .status(SiteStatus.DRAFT)
                .seoTitle(req.seoTitle())
                .seoDescription(req.seoDescription())
                .build();

        Page saved = pageRepository.save(page);
        log.info("Created page id={} site={} slug={}", saved.getId(), siteId, saved.getSlug());
        return saved;
    }

    @Transactional
    public Page update(Long id, PageRequests.UpdatePage req) {
        Page page = getById(id);
        if (req.title() != null) page.setTitle(req.title());
        if (req.slug() != null && !req.slug().equals(page.getSlug())) {
            if (pageRepository.existsBySiteIdAndSlug(page.getSite().getId(), req.slug())) {
                throw new ConflictException("Page slug already exists: " + req.slug());
            }
            page.setSlug(req.slug());
        }
        if (req.home() != null) {
            if (req.home() && !page.isHome()) {
                pageRepository.findBySiteIdAndHomeTrue(page.getSite().getId())
                        .ifPresent(p -> p.setHome(false));
            }
            page.setHome(req.home());
        }
        if (req.seoTitle() != null) page.setSeoTitle(req.seoTitle());
        if (req.seoDescription() != null) page.setSeoDescription(req.seoDescription());
        return page;
    }

    @Transactional
    public Page publish(Long id) {
        Page page = getById(id);
        page.setStatus(SiteStatus.PUBLISHED);
        return page;
    }

    @Transactional
    public void delete(Long id) {
        Page page = getById(id);
        if (page.isHome()) {
            throw new BadRequestException("Cannot delete the home page; promote another page to home first.");
        }
        pageRepository.delete(page);
    }

    @Transactional
    public void reorder(Long siteId, List<Long> pageIds) {
        List<Page> pages = pageRepository.findBySiteIdOrderByOrdAsc(siteId);
        if (pages.size() != pageIds.size()) {
            throw new BadRequestException("Reorder list must contain every page in the site.");
        }
        var byId = pages.stream().collect(java.util.stream.Collectors.toMap(Page::getId, p -> p));
        for (int i = 0; i < pageIds.size(); i++) {
            Page p = byId.get(pageIds.get(i));
            if (p == null) throw new BadRequestException("Unknown page id: " + pageIds.get(i));
            p.setOrd(i);
        }
    }
}
