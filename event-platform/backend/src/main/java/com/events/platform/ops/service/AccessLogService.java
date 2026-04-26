package com.events.platform.ops.service;

import com.events.platform.attendee.entity.AttendeeProfile;
import com.events.platform.attendee.repository.AttendeeProfileRepository;
import com.events.platform.exhibitor.entity.ExhibitorPass;
import com.events.platform.exhibitor.repository.ExhibitorPassRepository;
import com.events.platform.ops.dto.OpsDtos;
import com.events.platform.ops.entity.AccessLog;
import com.events.platform.ops.repository.AccessLogRepository;
import com.events.platform.user.entity.Organization;
import com.events.platform.user.entity.User;
import com.events.platform.user.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccessLogService {

    private final AccessLogRepository repository;
    private final ExhibitorPassRepository passRepository;
    private final AttendeeProfileRepository attendeeProfileRepository;
    private final OrganizationRepository organizationRepository;

    @Transactional(readOnly = true)
    public Page<AccessLog> list(Long organizationId, Pageable pageable) {
        if (organizationId == null) return repository.findAll(pageable);
        return repository.findByOrganizationId(organizationId, pageable);
    }

    @Transactional(readOnly = true)
    public Page<AccessLog> listByToken(String qrToken, Pageable pageable) {
        return repository.findByQrToken(qrToken, pageable);
    }

    /**
     * Looks up the pass by QR token and decides whether to grant access.
     * Either way, we record an entry in {@code access_logs} for auditability.
     */
    @Transactional
    public OpsDtos.ScanResult scan(OpsDtos.ScanRequest req, User scannedBy) {
        // First, try matching against an exhibitor pass.
        var passOpt = passRepository.findByQrToken(req.qrToken());

        if (passOpt.isEmpty()) {
            // Then try an attendee badge token.
            var badgeOpt = attendeeProfileRepository.findByBadgeToken(req.qrToken());
            if (badgeOpt.isPresent()) {
                AttendeeProfile profile = badgeOpt.get();
                Organization aorg = profile.getOrganization();
                String aholder = profile.getUser().fullName();
                AccessLog row = save(aorg, req, scannedBy, aholder, "ATTENDEE", true, "OK");
                return new OpsDtos.ScanResult(true, "OK", OpsDtos.AccessLogView.from(row));
            }
            AccessLog logRow = save(null, req, scannedBy, null, null, false, "Unknown QR token");
            return new OpsDtos.ScanResult(false, "Unknown QR token", OpsDtos.AccessLogView.from(logRow));
        }

        ExhibitorPass pass = passOpt.get();
        Organization org = pass.getExhibitor().getOrganization();
        String holder = pass.getHolderName();
        String role = pass.getRole();

        if (pass.isRevoked()) {
            AccessLog logRow = save(org, req, scannedBy, holder, role, false, "Pass revoked");
            return new OpsDtos.ScanResult(false, "Pass revoked", OpsDtos.AccessLogView.from(logRow));
        }

        LocalDate today = LocalDate.now();
        if (pass.getValidFrom() != null && today.isBefore(pass.getValidFrom())) {
            AccessLog logRow = save(org, req, scannedBy, holder, role, false, "Pass not yet valid");
            return new OpsDtos.ScanResult(false, "Pass not yet valid", OpsDtos.AccessLogView.from(logRow));
        }
        if (pass.getValidTo() != null && today.isAfter(pass.getValidTo())) {
            AccessLog logRow = save(org, req, scannedBy, holder, role, false, "Pass expired");
            return new OpsDtos.ScanResult(false, "Pass expired", OpsDtos.AccessLogView.from(logRow));
        }

        AccessLog logRow = save(org, req, scannedBy, holder, role, true, "OK");
        return new OpsDtos.ScanResult(true, "OK", OpsDtos.AccessLogView.from(logRow));
    }

    private AccessLog save(Organization org, OpsDtos.ScanRequest req, User scannedBy,
                           String holder, String role, boolean granted, String reason) {
        AccessLog row = AccessLog.builder()
                .organization(org)
                .qrToken(req.qrToken())
                .holderName(holder)
                .holderRole(role)
                .gate(req.gate())
                .scannedBy(scannedBy)
                .granted(granted)
                .reason(reason)
                .build();
        AccessLog saved = repository.save(row);
        log.info("Access scan token={} gate={} granted={} reason={}",
                req.qrToken(), req.gate(), granted, reason);
        return saved;
    }

    private Organization loadOrg(Long id) {
        if (id == null) return null;
        return organizationRepository.findById(id).orElse(null);
    }
}
