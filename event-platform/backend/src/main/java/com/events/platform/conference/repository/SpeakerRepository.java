package com.events.platform.conference.repository;

import com.events.platform.conference.entity.Speaker;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SpeakerRepository extends JpaRepository<Speaker, Long> {
    Page<Speaker> findByOrganizationId(Long organizationId, Pageable pageable);
    List<Speaker> findByOrganizationIdAndFeaturedTrue(Long organizationId);
}
