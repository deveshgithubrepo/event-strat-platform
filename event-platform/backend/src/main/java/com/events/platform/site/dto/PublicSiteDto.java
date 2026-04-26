package com.events.platform.site.dto;

import com.events.platform.site.entity.EventSite;
import com.events.platform.site.entity.Page;
import com.events.platform.site.entity.Section;
import lombok.Builder;

import java.util.List;
import java.util.Map;

@Builder
public record PublicSiteDto(
        String name,
        String slug,
        String subdomain,
        String description,
        String primaryColor,
        String secondaryColor,
        String logoUrl,
        String faviconUrl,
        String theme,
        List<PublicPage> pages
) {
    @Builder
    public record PublicPage(
            String title,
            String slug,
            boolean home,
            String seoTitle,
            String seoDescription,
            List<PublicSection> sections
    ) {}

    @Builder
    public record PublicSection(
            String type,
            Map<String, Object> props
    ) {}

    public static PublicSiteDto from(EventSite site, List<Page> pages, java.util.function.Function<Long, List<Section>> sectionLoader) {
        return PublicSiteDto.builder()
                .name(site.getName())
                .slug(site.getSlug())
                .subdomain(site.getSubdomain())
                .description(site.getDescription())
                .primaryColor(site.getPrimaryColor())
                .secondaryColor(site.getSecondaryColor())
                .logoUrl(site.getLogoUrl())
                .faviconUrl(site.getFaviconUrl())
                .theme(site.getTheme())
                .pages(pages.stream().map(p -> PublicPage.builder()
                        .title(p.getTitle())
                        .slug(p.getSlug())
                        .home(p.isHome())
                        .seoTitle(p.getSeoTitle())
                        .seoDescription(p.getSeoDescription())
                        .sections(sectionLoader.apply(p.getId()).stream()
                                .filter(Section::isVisible)
                                .map(s -> PublicSection.builder()
                                        .type(s.getType().name())
                                        .props(s.getProps())
                                        .build())
                                .toList())
                        .build()).toList())
                .build();
    }
}
