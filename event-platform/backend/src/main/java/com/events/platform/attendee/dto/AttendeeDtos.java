package com.events.platform.attendee.dto;

import com.events.platform.attendee.entity.AgendaItem;
import com.events.platform.attendee.entity.AttendeeProfile;
import com.events.platform.attendee.entity.ChatMessage;
import com.events.platform.attendee.entity.MeetingRequest;
import com.events.platform.conference.dto.ConferenceDtos;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;

import java.time.Instant;
import java.util.List;

public final class AttendeeDtos {
    private AttendeeDtos() {}

    @Builder
    public record ProfileView(
            Long id, Long userId, String email, String firstName, String lastName,
            String headline, String company, String roleTitle, String location,
            List<String> interests, List<String> lookingFor,
            String badgeToken, String badgeImageUrl,
            boolean allowNetworking
    ) {
        public static ProfileView from(AttendeeProfile p) {
            return ProfileView.builder()
                    .id(p.getId())
                    .userId(p.getUser().getId())
                    .email(p.getUser().getEmail())
                    .firstName(p.getUser().getFirstName())
                    .lastName(p.getUser().getLastName())
                    .headline(p.getHeadline())
                    .company(p.getCompany())
                    .roleTitle(p.getRoleTitle())
                    .location(p.getLocation())
                    .interests(p.getInterests())
                    .lookingFor(p.getLookingFor())
                    .badgeToken(p.getBadgeToken())
                    .badgeImageUrl("https://api.qrserver.com/v1/create-qr-code/?size=240x240&data=" + p.getBadgeToken())
                    .allowNetworking(p.isAllowNetworking())
                    .build();
        }
    }

    public record ProfileUpdate(
            @Size(max = 255) String headline,
            @Size(max = 255) String company,
            @Size(max = 255) String roleTitle,
            @Size(max = 255) String location,
            List<String> interests,
            List<String> lookingFor,
            Boolean allowNetworking
    ) {}

    @Builder
    public record DirectoryEntry(
            Long userId, String firstName, String lastName, String headline,
            String company, String roleTitle, String location, List<String> interests
    ) {
        public static DirectoryEntry from(AttendeeProfile p) {
            return DirectoryEntry.builder()
                    .userId(p.getUser().getId())
                    .firstName(p.getUser().getFirstName())
                    .lastName(p.getUser().getLastName())
                    .headline(p.getHeadline()).company(p.getCompany())
                    .roleTitle(p.getRoleTitle()).location(p.getLocation())
                    .interests(p.getInterests())
                    .build();
        }
    }

    // ---- OTP ----
    public record OtpRequest(@Email @NotBlank @Size(max = 255) String email) {}
    public record OtpVerify(
            @Email @NotBlank @Size(max = 255) String email,
            @NotBlank @Size(min = 4, max = 10) String code
    ) {}

    // ---- Agenda ----
    @Builder
    public record AgendaEntry(Long id, Instant bookmarkedAt, boolean attended,
                              ConferenceDtos.SessionView session) {
        public static AgendaEntry from(AgendaItem a) {
            return AgendaEntry.builder()
                    .id(a.getId())
                    .bookmarkedAt(a.getBookmarkedAt())
                    .attended(a.isAttended())
                    .session(ConferenceDtos.SessionView.from(a.getSession()))
                    .build();
        }
    }

    // ---- Networking ----
    public record MeetingCreate(
            @NotNull Long recipientUserId,
            String message,
            Instant proposedAt,
            @Size(max = 255) String location
    ) {}

    @Builder
    public record MeetingView(
            Long id, MeetingRequest.Status status,
            Long senderId, String senderName, Long recipientId, String recipientName,
            String message, Instant proposedAt, String location,
            Instant createdAt, Instant respondedAt
    ) {
        public static MeetingView from(MeetingRequest m) {
            return MeetingView.builder()
                    .id(m.getId()).status(m.getStatus())
                    .senderId(m.getSender().getId()).senderName(m.getSender().fullName())
                    .recipientId(m.getRecipient().getId()).recipientName(m.getRecipient().fullName())
                    .message(m.getMessage())
                    .proposedAt(m.getProposedAt()).location(m.getLocation())
                    .createdAt(m.getCreatedAt()).respondedAt(m.getRespondedAt())
                    .build();
        }
    }

    // ---- Chat ----
    public record SendMessage(
            @NotNull Long recipientUserId,
            @NotBlank @Size(max = 4000) String body
    ) {}

    @Builder
    public record ChatMessageView(
            Long id, Long senderId, String senderName, Long recipientId,
            String body, Instant sentAt, Instant readAt, boolean mine
    ) {
        public static ChatMessageView from(ChatMessage m, Long viewerId) {
            return ChatMessageView.builder()
                    .id(m.getId())
                    .senderId(m.getSender().getId()).senderName(m.getSender().fullName())
                    .recipientId(m.getRecipient().getId())
                    .body(m.getBody())
                    .sentAt(m.getSentAt()).readAt(m.getReadAt())
                    .mine(m.getSender().getId().equals(viewerId))
                    .build();
        }
    }

    @Builder
    public record ThreadSummary(
            Long peerId, String peerName, String lastMessage, Instant lastAt, long unread
    ) {}
}
