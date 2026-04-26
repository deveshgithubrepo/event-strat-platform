package com.events.platform.seating.controller;

import com.events.platform.common.response.ApiResponse;
import com.events.platform.seating.dto.SeatingDtos;
import com.events.platform.seating.service.SeatingService;
import com.events.platform.user.entity.User;
import com.events.platform.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class SeatingController {

    private final SeatingService seatingService;
    private final UserService userService;

    private Long currentOrgId(UserDetails principal, Long override) {
        if (override != null) return override;
        User u = userService.getByEmail(principal.getUsername());
        return u.getOrganization() == null ? 1L : u.getOrganization().getId();
    }

    // ----- Zones -----

    @GetMapping("/api/zones")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<SeatingDtos.ZoneView>> listZones(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(required = false) Long organizationId
    ) {
        Long orgId = currentOrgId(principal, organizationId);
        return ApiResponse.ok(seatingService.listZones(orgId).stream()
                .map(z -> SeatingDtos.ZoneView.from(z,
                        seatingService.countAssignedInZone(z.getId()),
                        seatingService.countAvailableInZone(z.getId())))
                .toList());
    }

    @PostMapping("/api/zones")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<SeatingDtos.ZoneView> createZone(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody SeatingDtos.ZoneCreate req
    ) {
        Long orgId = currentOrgId(principal, null);
        var z = seatingService.createZone(orgId, req);
        return ApiResponse.ok(SeatingDtos.ZoneView.from(z, 0, 0), "Zone created");
    }

    @PutMapping("/api/zones/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<SeatingDtos.ZoneView> updateZone(@PathVariable Long id,
                                                         @Valid @RequestBody SeatingDtos.ZoneUpdate req) {
        var z = seatingService.updateZone(id, req);
        return ApiResponse.ok(SeatingDtos.ZoneView.from(z,
                seatingService.countAssignedInZone(z.getId()),
                seatingService.countAvailableInZone(z.getId())), "Zone updated");
    }

    @DeleteMapping("/api/zones/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<Void> deleteZone(@PathVariable Long id) {
        seatingService.deleteZone(id);
        return ApiResponse.message("Zone deleted");
    }

    // ----- Seats -----

    @GetMapping("/api/zones/{zoneId}/seats")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<SeatingDtos.SeatView>> listSeats(@PathVariable Long zoneId) {
        return ApiResponse.ok(seatingService.listSeats(zoneId).stream()
                .map(SeatingDtos.SeatView::from).toList());
    }

    @PostMapping("/api/zones/{zoneId}/seats")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<SeatingDtos.SeatView> createSeat(@PathVariable Long zoneId,
                                                         @Valid @RequestBody SeatingDtos.SeatCreate req) {
        return ApiResponse.ok(SeatingDtos.SeatView.from(seatingService.createSeat(zoneId, req)), "Seat added");
    }

    @PostMapping("/api/seats/{id}/assign")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<SeatingDtos.SeatView> assign(@PathVariable Long id,
                                                     @Valid @RequestBody SeatingDtos.SeatAssign req) {
        return ApiResponse.ok(SeatingDtos.SeatView.from(seatingService.assign(id, req.userId(), req.notes())),
                "Seat assigned");
    }

    @PostMapping("/api/seats/{id}/unassign")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<SeatingDtos.SeatView> unassign(@PathVariable Long id) {
        return ApiResponse.ok(SeatingDtos.SeatView.from(seatingService.unassign(id)), "Seat unassigned");
    }

    @PostMapping("/api/seats/{id}/check-in")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER', 'STAFF')")
    public ApiResponse<SeatingDtos.SeatView> checkIn(@PathVariable Long id) {
        return ApiResponse.ok(SeatingDtos.SeatView.from(seatingService.checkIn(id)), "Checked in");
    }

    @PostMapping("/api/seats/{id}/block")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<SeatingDtos.SeatView> block(@PathVariable Long id,
                                                    @RequestParam(defaultValue = "true") boolean block) {
        return ApiResponse.ok(SeatingDtos.SeatView.from(seatingService.block(id, block)),
                block ? "Seat blocked" : "Seat unblocked");
    }

    // ----- VIPs -----

    @GetMapping("/api/vips")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<List<SeatingDtos.VipView>> listVips(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(required = false) Long organizationId
    ) {
        Long orgId = currentOrgId(principal, organizationId);
        return ApiResponse.ok(seatingService.listVips(orgId).stream()
                .map(SeatingDtos.VipView::from).toList());
    }

    @PostMapping("/api/vips")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<SeatingDtos.VipView> upsertVip(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody SeatingDtos.VipUpsert req
    ) {
        Long orgId = currentOrgId(principal, null);
        return ApiResponse.ok(SeatingDtos.VipView.from(seatingService.upsertVip(orgId, req)),
                "VIP profile saved");
    }

    @DeleteMapping("/api/vips/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<Void> removeVip(@PathVariable Long id) {
        seatingService.removeVip(id);
        return ApiResponse.message("VIP profile removed");
    }
}
