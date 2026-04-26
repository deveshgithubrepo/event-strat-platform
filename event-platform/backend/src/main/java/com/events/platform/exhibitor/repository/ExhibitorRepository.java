package com.events.platform.exhibitor.repository;

import com.events.platform.exhibitor.entity.Exhibitor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ExhibitorRepository extends JpaRepository<Exhibitor, Long> {
    Optional<Exhibitor> findByUserId(Long userId);
    Page<Exhibitor> findByOrganizationId(Long organizationId, Pageable pageable);
}
