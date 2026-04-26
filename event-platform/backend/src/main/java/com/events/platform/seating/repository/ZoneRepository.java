package com.events.platform.seating.repository;

import com.events.platform.seating.entity.Zone;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ZoneRepository extends JpaRepository<Zone, Long> {
    List<Zone> findByOrganizationIdOrderByName(Long organizationId);
}
