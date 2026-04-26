package com.events.platform.seating.service;

import com.events.platform.common.exception.BadRequestException;
import com.events.platform.common.exception.ConflictException;
import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.common.notification.Notification;
import com.events.platform.common.notification.NotificationService;
import com.events.platform.seating.dto.SeatingDtos;
import com.events.platform.seating.entity.Seat;
import com.events.platform.seating.entity.VipProfile;
import com.events.platform.seating.entity.Zone;
import com.events.platform.seating.repository.SeatRepository;
import com.events.platform.seating.repository.VipProfileRepository;
import com.events.platform.seating.repository.ZoneRepository;
import com.events.platform.user.entity.User;
import com.events.platform.user.repository.OrganizationRepository;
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
public class SeatingService {

    private final ZoneRepository zoneRepository;
    private final SeatRepository seatRepository;
    private final VipProfileRepository vipRepository;
    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    // ----- Zones -----

    @Transactional(readOnly = true)
    public List<Zone> listZones(Long organizationId) {
        return zoneRepository.findByOrganizationIdOrderByName(organizationId);
    }

    @Transactional(readOnly = true)
    public Zone getZone(Long id) {
        return zoneRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Zone", id));
    }

    @Transactional
    public Zone createZone(Long organizationId, SeatingDtos.ZoneCreate req) {
        var org = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", organizationId));
        Zone z = Zone.builder()
                .organization(org)
                .name(req.name())
                .type(req.type() == null ? Zone.Type.GENERAL : req.type())
                .capacity(req.capacity() == null ? 0 : req.capacity())
                .color(req.color() == null ? "#2563eb" : req.color())
                .description(req.description())
                .build();
        return zoneRepository.save(z);
    }

    @Transactional
    public Zone updateZone(Long id, SeatingDtos.ZoneUpdate req) {
        Zone z = getZone(id);
        if (req.name() != null) z.setName(req.name());
        if (req.type() != null) z.setType(req.type());
        if (req.capacity() != null) z.setCapacity(req.capacity());
        if (req.color() != null) z.setColor(req.color());
        if (req.description() != null) z.setDescription(req.description());
        return z;
    }

    @Transactional
    public void deleteZone(Long id) {
        zoneRepository.delete(getZone(id));
    }

    // ----- Seats -----

    @Transactional(readOnly = true)
    public List<Seat> listSeats(Long zoneId) {
        return seatRepository.findByZoneIdOrderByRowLabelAscSeatNumberAsc(zoneId);
    }

    @Transactional(readOnly = true)
    public Seat getSeat(Long id) {
        return seatRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Seat", id));
    }

    @Transactional
    public Seat createSeat(Long zoneId, SeatingDtos.SeatCreate req) {
        Zone z = getZone(zoneId);
        Seat s = Seat.builder()
                .zone(z).code(req.code()).rowLabel(req.rowLabel()).seatNumber(req.seatNumber())
                .status(Seat.Status.AVAILABLE).notes(req.notes())
                .build();
        try {
            return seatRepository.save(s);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            throw new ConflictException("Seat code already exists in this zone: " + req.code());
        }
    }

    @Transactional
    public Seat assign(Long seatId, Long userId, String notes) {
        Seat seat = getSeat(seatId);
        if (seat.getStatus() == Seat.Status.BLOCKED) {
            throw new BadRequestException("Seat is blocked.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        seat.setAssignedUser(user);
        seat.setStatus(Seat.Status.ASSIGNED);
        seat.setAssignedAt(Instant.now());
        if (notes != null) seat.setNotes(notes);

        notificationService.send(seat.getZone().getOrganization(),
                Notification.Channel.EMAIL, user.getEmail(),
                "Your seat has been assigned",
                "Hi " + (user.getFirstName() == null ? user.getEmail() : user.getFirstName()) +
                        ",\n\nYou have been assigned seat " + seat.getCode() +
                        " in " + seat.getZone().getName() + ". See you there!",
                "Seat", String.valueOf(seat.getId()));

        log.info("Seat {} assigned to user {}", seat.getCode(), user.getId());
        return seat;
    }

    @Transactional
    public Seat unassign(Long seatId) {
        Seat seat = getSeat(seatId);
        seat.setAssignedUser(null);
        seat.setAssignedAt(null);
        seat.setCheckedInAt(null);
        seat.setStatus(Seat.Status.AVAILABLE);
        return seat;
    }

    @Transactional
    public Seat checkIn(Long seatId) {
        Seat seat = getSeat(seatId);
        if (seat.getStatus() != Seat.Status.ASSIGNED) {
            throw new BadRequestException("Seat is not in ASSIGNED state.");
        }
        seat.setStatus(Seat.Status.CHECKED_IN);
        seat.setCheckedInAt(Instant.now());
        return seat;
    }

    @Transactional
    public Seat block(Long seatId, boolean block) {
        Seat seat = getSeat(seatId);
        seat.setStatus(block ? Seat.Status.BLOCKED : Seat.Status.AVAILABLE);
        return seat;
    }

    public long countAssignedInZone(Long zoneId) {
        return seatRepository.countByZoneIdAndStatus(zoneId, Seat.Status.ASSIGNED)
                + seatRepository.countByZoneIdAndStatus(zoneId, Seat.Status.CHECKED_IN);
    }

    public long countAvailableInZone(Long zoneId) {
        return seatRepository.countByZoneIdAndStatus(zoneId, Seat.Status.AVAILABLE);
    }

    // ----- VIP profiles -----

    @Transactional(readOnly = true)
    public List<VipProfile> listVips(Long organizationId) {
        return vipRepository.findByOrganizationId(organizationId);
    }

    @Transactional
    public VipProfile upsertVip(Long organizationId, SeatingDtos.VipUpsert req) {
        var org = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", organizationId));
        User user = userRepository.findById(req.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", req.userId()));
        VipProfile v = vipRepository.findByUserId(req.userId())
                .orElseGet(() -> VipProfile.builder().user(user).organization(org).build());
        if (req.tier() != null) v.setTier(req.tier());
        if (req.hostName() != null) v.setHostName(req.hostName());
        if (req.hostEmail() != null) v.setHostEmail(req.hostEmail());
        if (req.specialRequests() != null) v.setSpecialRequests(req.specialRequests());
        if (req.dietary() != null) v.setDietary(req.dietary());
        if (req.notes() != null) v.setNotes(req.notes());
        return vipRepository.save(v);
    }

    @Transactional
    public void removeVip(Long id) {
        VipProfile v = vipRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("VipProfile", id));
        vipRepository.delete(v);
    }
}
