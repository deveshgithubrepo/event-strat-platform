package com.events.platform.attendee.repository;

import com.events.platform.attendee.entity.AgendaItem;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AgendaItemRepository extends JpaRepository<AgendaItem, Long> {

    @EntityGraph(attributePaths = {"session", "session.track", "session.speakers"})
    List<AgendaItem> findByUserIdOrderByBookmarkedAtDesc(Long userId);

    Optional<AgendaItem> findByUserIdAndSessionId(Long userId, Long sessionId);

    boolean existsByUserIdAndSessionId(Long userId, Long sessionId);
}
