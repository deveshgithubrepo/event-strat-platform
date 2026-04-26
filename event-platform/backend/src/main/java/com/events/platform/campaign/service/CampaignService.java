package com.events.platform.campaign.service;

import com.events.platform.campaign.dto.CampaignDtos;
import com.events.platform.campaign.entity.Campaign;
import com.events.platform.campaign.repository.CampaignRepository;
import com.events.platform.common.exception.BadRequestException;
import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.common.notification.Notification;
import com.events.platform.common.notification.NotificationService;
import com.events.platform.user.entity.RoleType;
import com.events.platform.user.entity.User;
import com.events.platform.user.repository.OrganizationRepository;
import com.events.platform.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class CampaignService {

    private final CampaignRepository repository;
    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @Transactional(readOnly = true)
    public Campaign getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Campaign", id));
    }

    @Transactional(readOnly = true)
    public Page<Campaign> list(Long organizationId, Pageable pageable) {
        if (organizationId == null) return repository.findAll(pageable);
        return repository.findByOrganizationId(organizationId, pageable);
    }

    @Transactional
    public Campaign create(Long organizationId, User creator, CampaignDtos.Create req) {
        var org = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", organizationId));
        Campaign c = Campaign.builder()
                .organization(org)
                .name(req.name())
                .channel(req.channel())
                .audience(req.audience() == null ? Campaign.Audience.ALL : req.audience())
                .audienceFilter(req.audienceFilter())
                .subject(req.subject())
                .body(req.body())
                .scheduledAt(req.scheduledAt())
                .status(req.scheduledAt() == null ? Campaign.Status.DRAFT : Campaign.Status.SCHEDULED)
                .createdBy(creator)
                .build();
        return repository.save(c);
    }

    @Transactional
    public Campaign update(Long id, CampaignDtos.Update req) {
        Campaign c = getById(id);
        if (c.getStatus() == Campaign.Status.SENT) {
            throw new BadRequestException("Cannot edit a campaign that has already been sent.");
        }
        if (req.name() != null) c.setName(req.name());
        if (req.channel() != null) c.setChannel(req.channel());
        if (req.audience() != null) c.setAudience(req.audience());
        if (req.audienceFilter() != null) c.setAudienceFilter(req.audienceFilter());
        if (req.subject() != null) c.setSubject(req.subject());
        if (req.body() != null) c.setBody(req.body());
        if (req.scheduledAt() != null) {
            c.setScheduledAt(req.scheduledAt());
            c.setStatus(Campaign.Status.SCHEDULED);
        }
        return c;
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(getById(id));
    }

    /**
     * "Send" a campaign immediately. Resolves recipients from the audience filter,
     * dispatches one mock notification per recipient, and updates counts.
     */
    @Transactional
    public CampaignDtos.SendResult sendNow(Long id) {
        Campaign c = getById(id);
        if (c.getStatus() == Campaign.Status.SENT) {
            throw new BadRequestException("Campaign already sent");
        }

        c.setStatus(Campaign.Status.RUNNING);

        var recipients = resolveRecipients(c);
        long sent = 0, failed = 0, skipped = 0;
        for (User u : recipients) {
            String to = c.getChannel() == Campaign.Channel.SMS ? u.getPhone() : u.getEmail();
            if (to == null || to.isBlank()) { skipped++; continue; }
            try {
                Notification.Channel ch = switch (c.getChannel()) {
                    case EMAIL -> Notification.Channel.EMAIL;
                    case SMS -> Notification.Channel.SMS;
                    case PUSH -> Notification.Channel.PUSH;
                    case IN_APP -> Notification.Channel.IN_APP;
                };
                String body = renderBody(c.getBody(), u);
                notificationService.send(c.getOrganization(), ch, to,
                        c.getSubject(), body, "Campaign", String.valueOf(c.getId()));
                sent++;
            } catch (Exception e) {
                failed++;
                log.warn("Failed to send campaign {} to {}: {}", c.getId(), to, e.getMessage());
            }
        }

        c.setSentCount(sent);
        c.setFailedCount(failed);
        c.setSentAt(Instant.now());
        c.setStatus(Campaign.Status.SENT);

        log.info("Campaign sent id={} sent={} failed={} skipped={}", c.getId(), sent, failed, skipped);
        return new CampaignDtos.SendResult(sent, failed, skipped);
    }

    private java.util.List<User> resolveRecipients(Campaign c) {
        Long orgId = c.getOrganization().getId();
        return switch (c.getAudience()) {
            case ALL -> userRepository.findAll().stream()
                    .filter(u -> u.getOrganization() != null && orgId.equals(u.getOrganization().getId()))
                    .toList();
            case ATTENDEES -> usersWithRole(orgId, RoleType.ATTENDEE);
            case EXHIBITORS -> usersWithRole(orgId, RoleType.EXHIBITOR);
            case SPEAKERS -> usersWithRole(orgId, RoleType.ORGANIZER); // proxy — change when speaker role added
            case VIPS -> usersWithRole(orgId, RoleType.VIP);
            case STAFF -> usersWithRole(orgId, RoleType.STAFF);
            case CUSTOM -> java.util.List.of(); // hook for future segmenting
        };
    }

    private java.util.List<User> usersWithRole(Long orgId, RoleType role) {
        return userRepository.findAll().stream()
                .filter(u -> u.getOrganization() != null && orgId.equals(u.getOrganization().getId()))
                .filter(u -> u.getRoles().stream().anyMatch(r -> r.getName() == role))
                .toList();
    }

    private String renderBody(String template, User user) {
        if (template == null) return "";
        Set<String> tokens = Set.of("{{firstName}}", "{{lastName}}", "{{email}}", "{{name}}");
        String s = template;
        for (String t : tokens) {
            String v = switch (t) {
                case "{{firstName}}" -> user.getFirstName() == null ? "" : user.getFirstName();
                case "{{lastName}}" -> user.getLastName() == null ? "" : user.getLastName();
                case "{{email}}" -> user.getEmail();
                case "{{name}}" -> user.fullName();
                default -> "";
            };
            s = s.replace(t, v);
        }
        return s;
    }
}
