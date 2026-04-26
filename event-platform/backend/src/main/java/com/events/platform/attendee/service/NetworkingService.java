package com.events.platform.attendee.service;

import com.events.platform.attendee.dto.AttendeeDtos;
import com.events.platform.attendee.entity.MeetingRequest;
import com.events.platform.attendee.repository.MeetingRequestRepository;
import com.events.platform.common.exception.BadRequestException;
import com.events.platform.common.exception.ConflictException;
import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.common.notification.Notification;
import com.events.platform.common.notification.NotificationService;
import com.events.platform.user.entity.User;
import com.events.platform.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NetworkingService {

    private final MeetingRequestRepository repository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @Transactional(readOnly = true)
    public List<MeetingRequest> listForUser(Long userId) {
        return repository.findForUser(userId);
    }

    @Transactional
    public MeetingRequest create(User sender, AttendeeDtos.MeetingCreate req) {
        if (sender.getId().equals(req.recipientUserId())) {
            throw new BadRequestException("Cannot send a meeting request to yourself");
        }
        repository.findPendingBetween(sender.getId(), req.recipientUserId()).ifPresent(m -> {
            throw new ConflictException("A pending request already exists between these users");
        });

        User recipient = userRepository.findById(req.recipientUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User", req.recipientUserId()));

        MeetingRequest m = MeetingRequest.builder()
                .sender(sender).recipient(recipient)
                .message(req.message())
                .proposedAt(req.proposedAt())
                .location(req.location())
                .status(MeetingRequest.Status.PENDING)
                .build();
        MeetingRequest saved = repository.save(m);

        notificationService.send(sender.getOrganization(),
                Notification.Channel.IN_APP, recipient.getEmail(),
                "New connection request",
                sender.fullName() + " wants to connect"
                        + (req.message() == null ? "" : ": " + req.message()),
                "MeetingRequest", String.valueOf(saved.getId()));

        log.info("Meeting request id={} from {} to {}", saved.getId(), sender.getId(), recipient.getId());
        return saved;
    }

    @Transactional
    public MeetingRequest respond(Long id, User actor, MeetingRequest.Status decision) {
        if (decision != MeetingRequest.Status.ACCEPTED && decision != MeetingRequest.Status.DECLINED) {
            throw new BadRequestException("Decision must be ACCEPTED or DECLINED");
        }
        MeetingRequest m = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("MeetingRequest", id));
        if (!m.getRecipient().getId().equals(actor.getId())) {
            throw new BadRequestException("Only the recipient can respond to this request");
        }
        if (m.getStatus() != MeetingRequest.Status.PENDING) {
            throw new BadRequestException("Request has already been responded to");
        }
        m.setStatus(decision);
        m.setRespondedAt(Instant.now());

        notificationService.send(actor.getOrganization(),
                Notification.Channel.IN_APP, m.getSender().getEmail(),
                "Meeting request " + decision.name().toLowerCase(),
                actor.fullName() + " " + decision.name().toLowerCase() + " your meeting request.",
                "MeetingRequest", String.valueOf(m.getId()));
        return m;
    }

    @Transactional
    public MeetingRequest cancel(Long id, User actor) {
        MeetingRequest m = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("MeetingRequest", id));
        if (!m.getSender().getId().equals(actor.getId())) {
            throw new BadRequestException("Only the sender can cancel this request");
        }
        m.setStatus(MeetingRequest.Status.CANCELLED);
        m.setRespondedAt(Instant.now());
        return m;
    }
}
