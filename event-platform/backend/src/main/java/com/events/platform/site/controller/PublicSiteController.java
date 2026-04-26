package com.events.platform.site.controller;

import com.events.platform.common.response.ApiResponse;
import com.events.platform.site.dto.PublicSiteDto;
import com.events.platform.site.entity.EventSite;
import com.events.platform.site.entity.SiteStatus;
import com.events.platform.site.service.PageService;
import com.events.platform.site.service.SectionService;
import com.events.platform.site.service.SiteService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/sites")
@RequiredArgsConstructor
public class PublicSiteController {

    private final SiteService siteService;
    private final PageService pageService;
    private final SectionService sectionService;

    @GetMapping("/{slug}")
    public ApiResponse<PublicSiteDto> getSite(@PathVariable String slug) {
        EventSite site = siteService.getPublishedBySlug(slug);
        var pages = pageService.listForSite(site.getId()).stream()
                .filter(p -> p.getStatus() == SiteStatus.PUBLISHED)
                .toList();
        return ApiResponse.ok(PublicSiteDto.from(site, pages, sectionService::listForPage));
    }
}
