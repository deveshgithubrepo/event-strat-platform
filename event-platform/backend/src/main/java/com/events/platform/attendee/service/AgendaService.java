package com.events.platform.attendee.service;

import com.events.platform.attendee.entity.AgendaItem;
import com.events.platform.attendee.repository.AgendaItemRepository;
import com.events.platform.common.exception.ConflictException;
import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.conference.entity.Session;
import com.events.platform.conference.repository.SessionRepository;
import com.events.platform.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AgendaService {

    private final AgendaItemRepository agendaRepository;
    private final SessionRepository sessionRepository;

    @Transactional(readOnly = true)
    public List<AgendaItem> myAgenda(Long userId) {
        return agendaRepository.findByUserIdOrderByBookmarkedAtDesc(userId);
    }

    @Transactional
    public AgendaItem bookmark(User user, Long sessionId) {
        if (agendaRepository.existsByUserIdAndSessionId(user.getId(), sessionId)) {
            throw new ConflictException("Session already bookmarked");
        }
        Session s = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session", sessionId));
        AgendaItem item = AgendaItem.builder()
                .user(user).session(s)
                .build();
        return agendaRepository.save(item);
    }

    @Transactional
    public void unbookmark(Long userId, Long sessionId) {
        AgendaItem item = agendaRepository.findByUserIdAndSessionId(userId, sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Agenda item for session", sessionId));
        agendaRepository.delete(item);
    }

    @Transactional
    public AgendaItem markAttended(Long userId, Long sessionId, boolean attended) {
        AgendaItem item = agendaRepository.findByUserIdAndSessionId(userId, sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Agenda item for session", sessionId));
        item.setAttended(attended);
        return item;
    }
}
