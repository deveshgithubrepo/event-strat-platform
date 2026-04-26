package com.events.platform.seating.dto;

import com.events.platform.seating.entity.Seat;
import com.events.platform.seating.entity.VipProfile;
import com.events.platform.seating.entity.Zone;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;

import java.time.Instant;

public final class SeatingDtos {
    private SeatingDtos() {}

    @Builder
    public record ZoneView(Long id, String name, Zone.Type type, int capacity, String color,
                           String description, long assignedSeats, long availableSeats) {
        public static ZoneView from(Zone z, long assigned, long available) {
            return ZoneView.builder()
                    .id(z.getId()).name(z.getName()).type(z.getType())
                    .capacity(z.getCapacity()).color(z.getColor())
                    .description(z.getDescription())
                    .assignedSeats(assigned).availableSeats(available)
                    .build();
        }
    }

    public record ZoneCreate(
            @NotBlank @Size(max = 120) String name,
            Zone.Type type,
            Integer capacity,
            @Size(max = 20) String color,
            String description
    ) {}

    public record ZoneUpdate(
            @Size(max = 120) String name, Zone.Type type, Integer capacity,
            @Size(max = 20) String color, String description
    ) {}

    @Builder
    public record SeatView(
            Long id, Long zoneId, String zoneName, String code, String rowLabel, String seatNumber,
            Seat.Status status, Long assignedUserId, String assigneeName, String assigneeEmail,
            Instant assignedAt, Instant checkedInAt, String notes
    ) {
        public static SeatView from(Seat s) {
            return SeatView.builder()
                    .id(s.getId())
                    .zoneId(s.getZone().getId())
                    .zoneName(s.getZone().getName())
                    .code(s.getCode()).rowLabel(s.getRowLabel()).seatNumber(s.getSeatNumber())
                    .status(s.getStatus())
                    .assignedUserId(s.getAssignedUser() == null ? null : s.getAssignedUser().getId())
                    .assigneeName(s.getAssignedUser() == null ? null : s.getAssignedUser().fullName())
                    .assigneeEmail(s.getAssignedUser() == null ? null : s.getAssignedUser().getEmail())
                    .assignedAt(s.getAssignedAt())
                    .checkedInAt(s.getCheckedInAt())
                    .notes(s.getNotes())
                    .build();
        }
    }

    public record SeatCreate(
            @NotBlank @Size(max = 40) String code,
            @Size(max = 20) String rowLabel,
            @Size(max = 20) String seatNumber,
            String notes
    ) {}

    public record SeatAssign(@NotNull Long userId, String notes) {}

    @Builder
    public record VipView(
            Long id, Long userId, String userName, String userEmail,
            VipProfile.Tier tier, String hostName, String hostEmail,
            String specialRequests, String dietary, String notes
    ) {
        public static VipView from(VipProfile v) {
            return VipView.builder()
                    .id(v.getId())
                    .userId(v.getUser().getId())
                    .userName(v.getUser().fullName())
                    .userEmail(v.getUser().getEmail())
                    .tier(v.getTier())
                    .hostName(v.getHostName()).hostEmail(v.getHostEmail())
                    .specialRequests(v.getSpecialRequests())
                    .dietary(v.getDietary())
                    .notes(v.getNotes())
                    .build();
        }
    }

    public record VipUpsert(
            @NotNull Long userId,
            VipProfile.Tier tier,
            @Size(max = 255) String hostName,
            @Email @Size(max = 255) String hostEmail,
            String specialRequests,
            @Size(max = 255) String dietary,
            String notes
    ) {}
}
