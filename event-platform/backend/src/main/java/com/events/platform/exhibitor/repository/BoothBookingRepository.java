package com.events.platform.exhibitor.repository;

import com.events.platform.exhibitor.entity.BookingStatus;
import com.events.platform.exhibitor.entity.BoothBooking;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BoothBookingRepository extends JpaRepository<BoothBooking, Long> {

    @EntityGraph(attributePaths = {"booth", "exhibitor"})
    List<BoothBooking> findByExhibitorId(Long exhibitorId);

    Optional<BoothBooking> findByBoothIdAndStatusIn(Long boothId, List<BookingStatus> statuses);
}
