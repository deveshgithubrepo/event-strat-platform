package com.events.platform.site.service;

import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.site.dto.MediaDto;
import com.events.platform.site.entity.MediaAsset;
import com.events.platform.site.repository.MediaAssetRepository;
import com.events.platform.user.entity.Organization;
import com.events.platform.user.entity.User;
import com.events.platform.user.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MediaService {

    private final MediaAssetRepository mediaRepository;
    private final OrganizationRepository organizationRepository;

    @Transactional(readOnly = true)
    public Page<MediaAsset> list(Long organizationId, Pageable pageable) {
        if (organizationId == null) {
            return mediaRepository.findAll(pageable);
        }
        return mediaRepository.findByOrganizationId(organizationId, pageable);
    }

    @Transactional
    public MediaAsset create(Long organizationId, User uploader, MediaDto.Create req) {
        Organization org = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", organizationId));
        MediaAsset asset = MediaAsset.builder()
                .organization(org)
                .name(req.name())
                .url(req.url())
                .mimeType(req.mimeType())
                .sizeBytes(req.sizeBytes())
                .altText(req.altText())
                .uploadedBy(uploader)
                .build();
        return mediaRepository.save(asset);
    }

    @Transactional
    public void delete(Long id) {
        MediaAsset asset = mediaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Media", id));
        mediaRepository.delete(asset);
    }
}
