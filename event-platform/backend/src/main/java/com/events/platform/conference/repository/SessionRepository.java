package com.events.platform.conference.repository;

import com.events.platform.conference.entity.Session;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface SessionRepository extends JpaRepository<Session, Long> {

    @EntityGraph(attributePaths = {"track", "abstractSubmission", "speakers"})
    Page<Session> findByOrganizationId(Long organizationId, Pageable pageable);

    @EntityGraph(attributePaths = {"track", "abstractSubmission", "speakers"})
    List<Session> findByOrganizationIdAndStartsAtBetweenOrderByStartsAt(
            Long organizationId, Instant from, Instant to);

    @EntityGraph(attributePaths = {"track", "abstractSubmission", "speakers"})
    List<Session> findByOrganizationIdOrderByStartsAtAsc(Long organizationId);
}
