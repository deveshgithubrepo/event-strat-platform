package com.events.platform.attendee.service;

import com.events.platform.attendee.dto.AttendeeDtos;
import com.events.platform.attendee.entity.AttendeeProfile;
import com.events.platform.attendee.repository.AttendeeProfileRepository;
import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.user.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AttendeeProfileService {

    private final AttendeeProfileRepository repository;

    @Transactional
    public AttendeeProfile getOrCreateForUser(User user) {
        return repository.findByUserId(user.getId()).orElseGet(() -> {
            AttendeeProfile p = AttendeeProfile.builder()
                    .user(user)
                    .organization(user.getOrganization())
                    .badgeToken("BADGE-" + UUID.randomUUID().toString().replace("-", "").toUpperCase().substring(0, 16))
                    .interests(new ArrayList<>())
                    .lookingFor(new ArrayList<>())
                    .allowNetworking(true)
                    .build();
            log.info("Auto-created attendee profile for user id={}", user.getId());
            return repository.save(p);
        });
    }

    @Transactional
    public AttendeeProfile update(Long userId, AttendeeDtos.ProfileUpdate req) {
        AttendeeProfile p = repository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("AttendeeProfile", userId));
        if (req.headline() != null) p.setHeadline(req.headline());
        if (req.company() != null) p.setCompany(req.company());
        if (req.roleTitle() != null) p.setRoleTitle(req.roleTitle());
        if (req.location() != null) p.setLocation(req.location());
        if (req.interests() != null) p.setInterests(req.interests());
        if (req.lookingFor() != null) p.setLookingFor(req.lookingFor());
        if (req.allowNetworking() != null) p.setAllowNetworking(req.allowNetworking());
        return p;
    }

    @Transactional(readOnly = true)
    public List<AttendeeProfile> search(String q, Long organizationId) {
        if (q == null || q.isBlank()) return List.of();
        return repository.searchDirectory(q.trim(), organizationId);
    }
}
