package com.events.platform.seating.repository;

import com.events.platform.seating.entity.Seat;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SeatRepository extends JpaRepository<Seat, Long> {

    @EntityGraph(attributePaths = {"zone", "assignedUser"})
    List<Seat> findByZoneIdOrderByRowLabelAscSeatNumberAsc(Long zoneId);

    @EntityGraph(attributePaths = {"zone", "assignedUser"})
    List<Seat> findByAssignedUserId(Long userId);

    long countByZoneIdAndStatus(Long zoneId, Seat.Status status);
}
