package com.events.platform.site.repository;

import com.events.platform.site.entity.EventSite;
import com.events.platform.site.entity.SiteStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EventSiteRepository extends JpaRepository<EventSite, Long> {
    Optional<EventSite> findBySlug(String slug);
    Optional<EventSite> findBySlugAndStatus(String slug, SiteStatus status);
    boolean existsBySlug(String slug);
    Page<EventSite> findByOrganizationId(Long organizationId, Pageable pageable);
}
