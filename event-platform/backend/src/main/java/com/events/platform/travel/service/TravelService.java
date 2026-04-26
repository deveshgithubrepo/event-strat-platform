package com.events.platform.travel.service;

import com.events.platform.common.exception.BadRequestException;
import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.common.notification.Notification;
import com.events.platform.common.notification.NotificationService;
import com.events.platform.travel.dto.TravelDtos;
import com.events.platform.travel.entity.TravelRequest;
import com.events.platform.travel.repository.TravelRequestRepository;
import com.events.platform.user.entity.User;
import com.events.platform.user.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TravelService {

    private final TravelRequestRepository repository;
    private final OrganizationRepository organizationRepository;
    private final NotificationService notificationService;

    @Transactional(readOnly = true)
    public TravelRequest getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TravelRequest", id));
    }

    @Transactional(readOnly = true)
    public Page<TravelRequest> list(Long organizationId, Pageable pageable) {
        if (organizationId == null) return repository.findAll(pageable);
        return repository.findByOrganizationId(organizationId, pageable);
    }

    @Transactional(readOnly = true)
    public List<TravelRequest> listForUser(Long userId) {
        return repository.findByUserIdOrderByRequestedAtDesc(userId);
    }

    @Transactional
    public TravelRequest submit(Long organizationId, User requester, TravelDtos.Create req) {
        if (req.departAt() != null && req.returnAt() != null && !req.returnAt().isAfter(req.departAt())) {
            throw new BadRequestException("Return time must be after departure time");
        }
        var org = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", organizationId));
        TravelRequest t = TravelRequest.builder()
                .user(requester)
                .organization(org)
                .type(req.type())
                .origin(req.origin()).destination(req.destination())
                .departAt(req.departAt()).returnAt(req.returnAt())
                .notes(req.notes())
                .status(TravelRequest.Status.REQUESTED)
                .requestedAt(Instant.now())
                .build();
        TravelRequest saved = repository.save(t);
        log.info("Travel request submitted id={} user={} type={}", saved.getId(), requester.getId(), saved.getType());
        return saved;
    }

    @Transactional
    public TravelRequest decide(Long id, User approver, TravelDtos.Decision req) {
        TravelRequest t = getById(id);
        if (req.status() != TravelRequest.Status.APPROVED && req.status() != TravelRequest.Status.REJECTED) {
            throw new BadRequestException("Decision must be APPROVED or REJECTED");
        }
        t.setStatus(req.status());
        t.setApprovedAt(Instant.now());
        t.setApprovedBy(approver);
        if (req.notes() != null) t.setNotes(req.notes());

        notificationService.send(t.getOrganization(),
                Notification.Channel.EMAIL, t.getUser().getEmail(),
                "Your travel request was " + req.status().name().toLowerCase(),
                buildDecisionBody(t, req),
                "TravelRequest", String.valueOf(t.getId()));
        return t;
    }

    @Transactional
    public TravelRequest book(Long id, TravelDtos.BookingDetails req) {
        TravelRequest t = getById(id);
        if (t.getStatus() != TravelRequest.Status.APPROVED) {
            throw new BadRequestException("Travel request must be APPROVED before booking");
        }
        t.setConfirmationRef(req.confirmationRef());
        t.setCostCents(req.costCents());
        if (req.currency() != null) t.setCurrency(req.currency());
        t.setStatus(TravelRequest.Status.BOOKED);

        notificationService.send(t.getOrganization(),
                Notification.Channel.EMAIL, t.getUser().getEmail(),
                "Your travel is booked",
                "Confirmation: " + req.confirmationRef() +
                        "\n" + t.getType() + " " + (t.getOrigin() == null ? "" : t.getOrigin())
                        + " → " + (t.getDestination() == null ? "" : t.getDestination()),
                "TravelRequest", String.valueOf(t.getId()));
        return t;
    }

    @Transactional
    public TravelRequest cancel(Long id) {
        TravelRequest t = getById(id);
        if (t.getStatus() == TravelRequest.Status.COMPLETED) {
            throw new BadRequestException("Cannot cancel a completed trip");
        }
        t.setStatus(TravelRequest.Status.CANCELLED);
        return t;
    }

    @Transactional
    public TravelRequest complete(Long id) {
        TravelRequest t = getById(id);
        t.setStatus(TravelRequest.Status.COMPLETED);
        return t;
    }

    private String buildDecisionBody(TravelRequest t, TravelDtos.Decision req) {
        StringBuilder sb = new StringBuilder("Your ").append(t.getType()).append(" request to ")
                .append(t.getDestination() == null ? "(destination unspecified)" : t.getDestination())
                .append(" was ").append(req.status().name().toLowerCase()).append(".\n");
        if (req.notes() != null) sb.append("\nNotes: ").append(req.notes()).append("\n");
        return sb.toString();
    }
}
