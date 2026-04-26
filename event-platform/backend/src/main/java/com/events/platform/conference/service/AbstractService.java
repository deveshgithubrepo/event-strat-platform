package com.events.platform.conference.service;

import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.conference.dto.ConferenceDtos;
import com.events.platform.conference.entity.AbstractStatus;
import com.events.platform.conference.entity.AbstractSubmission;
import com.events.platform.conference.repository.AbstractRepository;
import com.events.platform.conference.repository.ReviewRepository;
import com.events.platform.conference.repository.TrackRepository;
import com.events.platform.user.entity.Organization;
import com.events.platform.user.entity.User;
import com.events.platform.user.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.OptionalDouble;

@Slf4j
@Service
@RequiredArgsConstructor
public class AbstractService {

    private final AbstractRepository abstractRepository;
    private final ReviewRepository reviewRepository;
    private final TrackRepository trackRepository;
    private final OrganizationRepository organizationRepository;

    @Transactional(readOnly = true)
    public AbstractSubmission getById(Long id) {
        return abstractRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Abstract", id));
    }

    @Transactional(readOnly = true)
    public Page<AbstractSubmission> list(Long organizationId, AbstractStatus status, Pageable pageable) {
        if (status != null) return abstractRepository.findByOrganizationIdAndStatus(organizationId, status, pageable);
        return abstractRepository.findByOrganizationId(organizationId, pageable);
    }

    @Transactional
    public AbstractSubmission submit(Long organizationId, User submitter, ConferenceDtos.AbstractCreate req) {
        Organization org = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", organizationId));
        AbstractSubmission a = AbstractSubmission.builder()
                .organization(org)
                .submitter(submitter)
                .title(req.title())
                .summary(req.summary())
                .body(req.body())
                .status(AbstractStatus.SUBMITTED)
                .submittedAt(Instant.now())
                .build();
        if (req.trackId() != null) {
            a.setTrack(trackRepository.findById(req.trackId())
                    .orElseThrow(() -> new ResourceNotFoundException("Track", req.trackId())));
        }
        AbstractSubmission saved = abstractRepository.save(a);
        log.info("Abstract submitted id={} title={}", saved.getId(), saved.getTitle());
        return saved;
    }

    @Transactional
    public AbstractSubmission update(Long id, ConferenceDtos.AbstractUpdate req) {
        AbstractSubmission a = getById(id);
        if (req.title() != null) a.setTitle(req.title());
        if (req.summary() != null) a.setSummary(req.summary());
        if (req.body() != null) a.setBody(req.body());
        if (req.status() != null) a.setStatus(req.status());
        if (req.decisionNotes() != null) a.setDecisionNotes(req.decisionNotes());
        if (req.trackId() != null) {
            a.setTrack(trackRepository.findById(req.trackId())
                    .orElseThrow(() -> new ResourceNotFoundException("Track", req.trackId())));
        }
        return a;
    }

    @Transactional
    public AbstractSubmission decide(Long id, ConferenceDtos.AbstractDecision req) {
        AbstractSubmission a = getById(id);
        a.setStatus(req.status());
        a.setDecisionNotes(req.decisionNotes());
        a.setDecidedAt(Instant.now());
        return a;
    }

    @Transactional(readOnly = true)
    public ReviewSummary reviewSummary(Long abstractId) {
        var reviews = reviewRepository.findByAbstractSubmissionId(abstractId);
        OptionalDouble avg = reviews.stream()
                .filter(r -> r.getScore() != null)
                .mapToInt(r -> r.getScore())
                .average();
        return new ReviewSummary(reviews.size(), avg.isPresent() ? avg.getAsDouble() : null);
    }

    public record ReviewSummary(int count, Double average) {}
}
