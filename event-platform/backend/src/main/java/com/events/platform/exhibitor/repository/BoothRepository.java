package com.events.platform.exhibitor.repository;

import com.events.platform.exhibitor.entity.Booth;
import com.events.platform.exhibitor.entity.BoothStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BoothRepository extends JpaRepository<Booth, Long> {
    Optional<Booth> findByCode(String code);
    Page<Booth> findByOrganizationId(Long organizationId, Pageable pageable);
    List<Booth> findByOrganizationIdAndStatus(Long organizationId, BoothStatus status);
}
