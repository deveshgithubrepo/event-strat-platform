package com.events.platform.seating.repository;

import com.events.platform.seating.entity.VipProfile;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VipProfileRepository extends JpaRepository<VipProfile, Long> {

    @EntityGraph(attributePaths = {"user"})
    List<VipProfile> findByOrganizationId(Long organizationId);

    Optional<VipProfile> findByUserId(Long userId);
}
