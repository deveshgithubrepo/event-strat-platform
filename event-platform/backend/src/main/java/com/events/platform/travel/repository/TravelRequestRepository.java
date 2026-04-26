package com.events.platform.travel.repository;

import com.events.platform.travel.entity.TravelRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TravelRequestRepository extends JpaRepository<TravelRequest, Long> {

    @EntityGraph(attributePaths = {"user", "approvedBy"})
    Page<TravelRequest> findByOrganizationId(Long organizationId, Pageable pageable);

    @EntityGraph(attributePaths = {"user", "approvedBy"})
    List<TravelRequest> findByUserIdOrderByRequestedAtDesc(Long userId);
}
