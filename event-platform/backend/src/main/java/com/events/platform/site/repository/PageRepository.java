package com.events.platform.site.repository;

import com.events.platform.site.entity.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PageRepository extends JpaRepository<Page, Long> {
    List<Page> findBySiteIdOrderByOrdAsc(Long siteId);
    Optional<Page> findBySiteIdAndSlug(Long siteId, String slug);
    Optional<Page> findBySiteIdAndHomeTrue(Long siteId);
    boolean existsBySiteIdAndSlug(Long siteId, String slug);
}
