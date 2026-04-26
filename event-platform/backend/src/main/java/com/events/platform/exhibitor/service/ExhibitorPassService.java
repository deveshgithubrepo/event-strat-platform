package com.events.platform.exhibitor.service;

import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.exhibitor.dto.ExhibitorDtos;
import com.events.platform.exhibitor.entity.Exhibitor;
import com.events.platform.exhibitor.entity.ExhibitorPass;
import com.events.platform.exhibitor.repository.ExhibitorPassRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExhibitorPassService {

    private final ExhibitorPassRepository passRepository;
    private final ExhibitorService exhibitorService;

    @Transactional
    public ExhibitorPass issue(Long exhibitorId, ExhibitorDtos.PassCreate req) {
        Exhibitor exhibitor = exhibitorService.getById(exhibitorId);
        String token = "PASS-" + UUID.randomUUID().toString().toUpperCase().replace("-", "").substring(0, 16);
        ExhibitorPass pass = ExhibitorPass.builder()
                .exhibitor(exhibitor)
                .holderName(req.holderName())
                .holderEmail(req.holderEmail())
                .role(req.role() == null ? "STAFF" : req.role())
                .qrToken(token)
                .validFrom(req.validFrom())
                .validTo(req.validTo())
                .revoked(false)
                .build();
        ExhibitorPass saved = passRepository.save(pass);
        log.info("Issued pass id={} exhibitor={} token={}", saved.getId(), exhibitorId, token);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<ExhibitorPass> listFor(Long exhibitorId) {
        return passRepository.findByExhibitorIdOrderByCreatedAtDesc(exhibitorId);
    }

    @Transactional(readOnly = true)
    public ExhibitorPass verify(String qrToken) {
        return passRepository.findByQrToken(qrToken)
                .orElseThrow(() -> new ResourceNotFoundException("Pass", qrToken));
    }

    @Transactional
    public ExhibitorPass revoke(Long passId) {
        ExhibitorPass pass = passRepository.findById(passId)
                .orElseThrow(() -> new ResourceNotFoundException("Pass", passId));
        pass.setRevoked(true);
        return pass;
    }
}
