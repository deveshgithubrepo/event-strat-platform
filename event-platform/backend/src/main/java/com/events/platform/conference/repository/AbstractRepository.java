package com.events.platform.conference.repository;

import com.events.platform.conference.entity.AbstractStatus;
import com.events.platform.conference.entity.AbstractSubmission;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AbstractRepository extends JpaRepository<AbstractSubmission, Long> {

    @EntityGraph(attributePaths = {"track", "submitter"})
    Page<AbstractSubmission> findByOrganizationId(Long organizationId, Pageable pageable);

    @EntityGraph(attributePaths = {"track", "submitter"})
    Page<AbstractSubmission> findByOrganizationIdAndStatus(Long organizationId, AbstractStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"track", "submitter"})
    Optional<AbstractSubmission> findWithRelationsById(Long id);

    List<AbstractSubmission> findBySubmitterId(Long submitterId);
}
