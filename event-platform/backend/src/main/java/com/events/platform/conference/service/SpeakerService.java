package com.events.platform.conference.service;

import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.conference.dto.ConferenceDtos;
import com.events.platform.conference.entity.Speaker;
import com.events.platform.conference.repository.SpeakerRepository;
import com.events.platform.user.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class SpeakerService {

    private final SpeakerRepository speakerRepository;
    private final OrganizationRepository organizationRepository;

    @Transactional(readOnly = true)
    public Page<Speaker> list(Long organizationId, Pageable pageable) {
        if (organizationId == null) return speakerRepository.findAll(pageable);
        return speakerRepository.findByOrganizationId(organizationId, pageable);
    }

    @Transactional(readOnly = true)
    public Speaker getById(Long id) {
        return speakerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Speaker", id));
    }

    @Transactional(readOnly = true)
    public List<Speaker> getAllByIds(Set<Long> ids) {
        return speakerRepository.findAllById(ids);
    }

    @Transactional
    public Speaker create(Long organizationId, ConferenceDtos.SpeakerCreate req) {
        var org = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", organizationId));
        Speaker s = Speaker.builder()
                .organization(org)
                .name(req.name()).email(req.email())
                .title(req.title()).company(req.company())
                .bio(req.bio()).photoUrl(req.photoUrl())
                .twitter(req.twitter()).linkedin(req.linkedin())
                .website(req.website())
                .featured(Boolean.TRUE.equals(req.featured()))
                .build();
        return speakerRepository.save(s);
    }

    @Transactional
    public Speaker update(Long id, ConferenceDtos.SpeakerUpdate req) {
        Speaker s = getById(id);
        if (req.name() != null) s.setName(req.name());
        if (req.email() != null) s.setEmail(req.email());
        if (req.title() != null) s.setTitle(req.title());
        if (req.company() != null) s.setCompany(req.company());
        if (req.bio() != null) s.setBio(req.bio());
        if (req.photoUrl() != null) s.setPhotoUrl(req.photoUrl());
        if (req.twitter() != null) s.setTwitter(req.twitter());
        if (req.linkedin() != null) s.setLinkedin(req.linkedin());
        if (req.website() != null) s.setWebsite(req.website());
        if (req.featured() != null) s.setFeatured(req.featured());
        return s;
    }

    @Transactional
    public void delete(Long id) {
        speakerRepository.delete(getById(id));
    }
}
