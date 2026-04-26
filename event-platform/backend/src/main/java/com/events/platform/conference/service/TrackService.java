package com.events.platform.conference.service;

import com.events.platform.common.exception.ConflictException;
import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.conference.dto.ConferenceDtos;
import com.events.platform.conference.entity.Track;
import com.events.platform.conference.repository.TrackRepository;
import com.events.platform.user.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TrackService {

    private final TrackRepository trackRepository;
    private final OrganizationRepository organizationRepository;

    @Transactional(readOnly = true)
    public List<Track> list(Long organizationId) {
        return trackRepository.findByOrganizationIdOrderByOrdAsc(organizationId);
    }

    @Transactional(readOnly = true)
    public Track getById(Long id) {
        return trackRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Track", id));
    }

    @Transactional
    public Track create(Long organizationId, ConferenceDtos.TrackCreate req) {
        if (trackRepository.existsByOrganizationIdAndSlug(organizationId, req.slug())) {
            throw new ConflictException("Track slug already exists in this organization");
        }
        var org = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", organizationId));
        int nextOrd = trackRepository.findByOrganizationIdOrderByOrdAsc(organizationId).size();
        Track t = Track.builder()
                .organization(org).name(req.name()).slug(req.slug())
                .description(req.description())
                .color(req.color() == null ? "#2563eb" : req.color())
                .ord(nextOrd)
                .build();
        return trackRepository.save(t);
    }

    @Transactional
    public Track update(Long id, ConferenceDtos.TrackUpdate req) {
        Track t = getById(id);
        if (req.name() != null) t.setName(req.name());
        if (req.description() != null) t.setDescription(req.description());
        if (req.color() != null) t.setColor(req.color());
        if (req.ord() != null) t.setOrd(req.ord());
        return t;
    }

    @Transactional
    public void delete(Long id) {
        trackRepository.delete(getById(id));
    }
}
