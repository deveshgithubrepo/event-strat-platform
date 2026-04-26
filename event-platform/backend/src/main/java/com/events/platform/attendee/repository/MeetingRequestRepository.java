package com.events.platform.attendee.repository;

import com.events.platform.attendee.entity.MeetingRequest;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MeetingRequestRepository extends JpaRepository<MeetingRequest, Long> {

    @EntityGraph(attributePaths = {"sender", "recipient"})
    @Query("""
           SELECT m FROM MeetingRequest m
           WHERE m.sender.id = :userId OR m.recipient.id = :userId
           ORDER BY m.createdAt DESC
           """)
    List<MeetingRequest> findForUser(@Param("userId") Long userId);

    @Query("""
           SELECT m FROM MeetingRequest m
           WHERE ((m.sender.id = :a AND m.recipient.id = :b)
               OR (m.sender.id = :b AND m.recipient.id = :a))
             AND m.status = :status
           """)
    Optional<MeetingRequest> findBetweenWithStatus(@Param("a") Long a,
                                                   @Param("b") Long b,
                                                   @Param("status") MeetingRequest.Status status);

    default Optional<MeetingRequest> findPendingBetween(Long a, Long b) {
        return findBetweenWithStatus(a, b, MeetingRequest.Status.PENDING);
    }
}
