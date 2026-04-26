package com.events.platform.attendee.repository;

import com.events.platform.attendee.entity.AttendeeProfile;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AttendeeProfileRepository extends JpaRepository<AttendeeProfile, Long> {

    @EntityGraph(attributePaths = {"user"})
    Optional<AttendeeProfile> findByUserId(Long userId);

    Optional<AttendeeProfile> findByBadgeToken(String badgeToken);

    @EntityGraph(attributePaths = {"user"})
    @Query("""
           SELECT p FROM AttendeeProfile p
           WHERE p.allowNetworking = true
             AND (:orgId IS NULL OR p.organization.id = :orgId)
             AND (
                  LOWER(p.user.email)     LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(p.user.firstName) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(p.user.lastName)  LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(COALESCE(p.headline, '')) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(COALESCE(p.company, '')) LIKE LOWER(CONCAT('%', :q, '%'))
             )
           """)
    List<AttendeeProfile> searchDirectory(@Param("q") String q, @Param("orgId") Long orgId);
}
