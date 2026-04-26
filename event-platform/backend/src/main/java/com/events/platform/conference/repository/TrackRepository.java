package com.events.platform.conference.repository;

import com.events.platform.conference.entity.Track;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TrackRepository extends JpaRepository<Track, Long> {
    List<Track> findByOrganizationIdOrderByOrdAsc(Long organizationId);
    boolean existsByOrganizationIdAndSlug(Long organizationId, String slug);
}
