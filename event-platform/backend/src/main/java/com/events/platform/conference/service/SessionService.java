package com.events.platform.conference.service;

import com.events.platform.common.exception.BadRequestException;
import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.conference.dto.ConferenceDtos;
import com.events.platform.conference.entity.Session;
import com.events.platform.conference.entity.SessionStatus;
import com.events.platform.conference.entity.Speaker;
import com.events.platform.conference.repository.AbstractRepository;
import com.events.platform.conference.repository.SessionRepository;
import com.events.platform.conference.repository.TrackRepository;
import com.events.platform.user.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class SessionService {

    private final SessionRepository sessionRepository;
    private final TrackRepository trackRepository;
    private final AbstractRepository abstractRepository;
    private final SpeakerService speakerService;
    private final OrganizationRepository organizationRepository;

    @Transactional(readOnly = true)
    public Page<Session> list(Long organizationId, Pageable pageable) {
        if (organizationId == null) return sessionRepository.findAll(pageable);
        return sessionRepository.findByOrganizationId(organizationId, pageable);
    }

    @Transactional(readOnly = true)
    public List<Session> schedule(Long organizationId) {
        return sessionRepository.findByOrganizationIdOrderByStartsAtAsc(organizationId);
    }

    @Transactional(readOnly = true)
    public List<Session> scheduleBetween(Long organizationId, Instant from, Instant to) {
        return sessionRepository.findByOrganizationIdAndStartsAtBetweenOrderByStartsAt(organizationId, from, to);
    }

    @Transactional(readOnly = true)
    public Session getById(Long id) {
        return sessionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Session", id));
    }

    @Transactional
    public Session create(Long organizationId, ConferenceDtos.SessionCreate req) {
        if (!req.endsAt().isAfter(req.startsAt())) {
            throw new BadRequestException("Session must end after it starts");
        }
        var org = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", organizationId));
        Session s = Session.builder()
                .organization(org)
                .title(req.title())
                .description(req.description())
                .startsAt(req.startsAt())
                .endsAt(req.endsAt())
                .room(req.room())
                .capacity(req.capacity())
                .status(SessionStatus.SCHEDULED)
                .build();
        if (req.trackId() != null) {
            s.setTrack(trackRepository.findById(req.trackId())
                    .orElseThrow(() -> new ResourceNotFoundException("Track", req.trackId())));
        }
        if (req.abstractId() != null) {
            s.setAbstractSubmission(abstractRepository.findById(req.abstractId())
                    .orElseThrow(() -> new ResourceNotFoundException("Abstract", req.abstractId())));
        }
        if (req.speakerIds() != null && !req.speakerIds().isEmpty()) {
            s.setSpeakers(new HashSet<>(speakerService.getAllByIds(req.speakerIds())));
        }
        Session saved = sessionRepository.save(s);
        log.info("Session created id={} title={}", saved.getId(), saved.getTitle());
        return saved;
    }

    @Transactional
    public Session update(Long id, ConferenceDtos.SessionUpdate req) {
        Session s = getById(id);
        if (req.title() != null) s.setTitle(req.title());
        if (req.description() != null) s.setDescription(req.description());
        if (req.startsAt() != null) s.setStartsAt(req.startsAt());
        if (req.endsAt() != null) s.setEndsAt(req.endsAt());
        if (s.getEndsAt() != null && s.getStartsAt() != null && !s.getEndsAt().isAfter(s.getStartsAt())) {
            throw new BadRequestException("Session must end after it starts");
        }
        if (req.room() != null) s.setRoom(req.room());
        if (req.capacity() != null) s.setCapacity(req.capacity());
        if (req.status() != null) s.setStatus(req.status());
        if (req.trackId() != null) {
            s.setTrack(trackRepository.findById(req.trackId())
                    .orElseThrow(() -> new ResourceNotFoundException("Track", req.trackId())));
        }
        if (req.speakerIds() != null) {
            Set<Speaker> resolved = new HashSet<>(speakerService.getAllByIds(req.speakerIds()));
            s.setSpeakers(resolved);
        }
        return s;
    }

    @Transactional
    public void delete(Long id) {
        sessionRepository.delete(getById(id));
    }
}
