package com.events.platform.conference.dto;

import com.events.platform.conference.entity.*;
import jakarta.validation.constraints.*;
import lombok.Builder;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public final class ConferenceDtos {
    private ConferenceDtos() {}

    @Builder
    public record TrackView(Long id, String name, String slug, String description, String color, int ord) {
        public static TrackView from(Track t) {
            return TrackView.builder()
                    .id(t.getId()).name(t.getName()).slug(t.getSlug())
                    .description(t.getDescription()).color(t.getColor()).ord(t.getOrd())
                    .build();
        }
    }

    public record TrackCreate(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 120) @Pattern(regexp = "^[a-z0-9](?:[a-z0-9-]*[a-z0-9])?$") String slug,
            String description,
            @Size(max = 20) String color
    ) {}

    public record TrackUpdate(
            @Size(max = 120) String name, String description, @Size(max = 20) String color, Integer ord
    ) {}

    @Builder
    public record TopicView(Long id, Long trackId, String name, String description) {
        public static TopicView from(Topic t) {
            return TopicView.builder()
                    .id(t.getId()).trackId(t.getTrack().getId())
                    .name(t.getName()).description(t.getDescription())
                    .build();
        }
    }

    public record TopicCreate(@NotBlank @Size(max = 120) String name, String description) {}

    @Builder
    public record SpeakerView(
            Long id, Long userId, String name, String email, String title, String company,
            String bio, String photoUrl, String twitter, String linkedin, String website, boolean featured
    ) {
        public static SpeakerView from(Speaker s) {
            return SpeakerView.builder()
                    .id(s.getId())
                    .userId(s.getUser() == null ? null : s.getUser().getId())
                    .name(s.getName()).email(s.getEmail())
                    .title(s.getTitle()).company(s.getCompany())
                    .bio(s.getBio()).photoUrl(s.getPhotoUrl())
                    .twitter(s.getTwitter()).linkedin(s.getLinkedin())
                    .website(s.getWebsite()).featured(s.isFeatured())
                    .build();
        }
    }

    public record SpeakerCreate(
            @NotBlank @Size(max = 255) String name,
            @Email @Size(max = 255) String email,
            @Size(max = 255) String title,
            @Size(max = 255) String company,
            String bio,
            @Size(max = 1000) String photoUrl,
            @Size(max = 120) String twitter,
            @Size(max = 255) String linkedin,
            @Size(max = 500) String website,
            Boolean featured
    ) {}

    public record SpeakerUpdate(
            @Size(max = 255) String name, @Email @Size(max = 255) String email,
            @Size(max = 255) String title, @Size(max = 255) String company,
            String bio, @Size(max = 1000) String photoUrl,
            @Size(max = 120) String twitter, @Size(max = 255) String linkedin,
            @Size(max = 500) String website, Boolean featured
    ) {}

    @Builder
    public record AbstractView(
            Long id, Long submitterUserId, String submitterName, Long trackId, String trackName,
            String title, String summary, String body, AbstractStatus status,
            String decisionNotes, Instant submittedAt, Instant decidedAt,
            int reviewCount, Double averageScore
    ) {
        public static AbstractView from(AbstractSubmission a, int reviewCount, Double averageScore) {
            return AbstractView.builder()
                    .id(a.getId())
                    .submitterUserId(a.getSubmitter() == null ? null : a.getSubmitter().getId())
                    .submitterName(a.getSubmitter() == null ? null : a.getSubmitter().fullName())
                    .trackId(a.getTrack() == null ? null : a.getTrack().getId())
                    .trackName(a.getTrack() == null ? null : a.getTrack().getName())
                    .title(a.getTitle()).summary(a.getSummary()).body(a.getBody())
                    .status(a.getStatus()).decisionNotes(a.getDecisionNotes())
                    .submittedAt(a.getSubmittedAt()).decidedAt(a.getDecidedAt())
                    .reviewCount(reviewCount).averageScore(averageScore)
                    .build();
        }
    }

    public record AbstractCreate(
            @NotBlank @Size(max = 255) String title,
            @Size(max = 1000) String summary,
            @NotBlank String body,
            Long trackId
    ) {}

    public record AbstractUpdate(
            @Size(max = 255) String title,
            @Size(max = 1000) String summary,
            String body,
            Long trackId,
            AbstractStatus status,
            String decisionNotes
    ) {}

    public record AbstractDecision(
            @NotNull AbstractStatus status,
            String decisionNotes
    ) {}

    @Builder
    public record ReviewView(
            Long id, Long abstractId, Long reviewerUserId, String reviewerName,
            Integer score, Recommendation recommendation, String comments,
            Instant submittedAt, Instant createdAt
    ) {
        public static ReviewView from(Review r) {
            return ReviewView.builder()
                    .id(r.getId())
                    .abstractId(r.getAbstractSubmission().getId())
                    .reviewerUserId(r.getReviewer().getId())
                    .reviewerName(r.getReviewer().fullName())
                    .score(r.getScore())
                    .recommendation(r.getRecommendation())
                    .comments(r.getComments())
                    .submittedAt(r.getSubmittedAt())
                    .createdAt(r.getCreatedAt())
                    .build();
        }
    }

    public record ReviewUpsert(
            @Min(1) @Max(5) Integer score,
            Recommendation recommendation,
            String comments
    ) {}

    @Builder
    public record SessionView(
            Long id, Long trackId, String trackName, Long abstractId,
            String title, String description, Instant startsAt, Instant endsAt,
            String room, Integer capacity, SessionStatus status,
            List<SpeakerView> speakers
    ) {
        public static SessionView from(Session s) {
            return SessionView.builder()
                    .id(s.getId())
                    .trackId(s.getTrack() == null ? null : s.getTrack().getId())
                    .trackName(s.getTrack() == null ? null : s.getTrack().getName())
                    .abstractId(s.getAbstractSubmission() == null ? null : s.getAbstractSubmission().getId())
                    .title(s.getTitle())
                    .description(s.getDescription())
                    .startsAt(s.getStartsAt())
                    .endsAt(s.getEndsAt())
                    .room(s.getRoom())
                    .capacity(s.getCapacity())
                    .status(s.getStatus())
                    .speakers(s.getSpeakers().stream().map(SpeakerView::from).collect(Collectors.toList()))
                    .build();
        }
    }

    public record SessionCreate(
            @NotBlank @Size(max = 255) String title,
            String description,
            @NotNull Instant startsAt,
            @NotNull Instant endsAt,
            @Size(max = 120) String room,
            Integer capacity,
            Long trackId,
            Long abstractId,
            Set<Long> speakerIds
    ) {}

    public record SessionUpdate(
            @Size(max = 255) String title,
            String description,
            Instant startsAt,
            Instant endsAt,
            @Size(max = 120) String room,
            Integer capacity,
            SessionStatus status,
            Long trackId,
            Set<Long> speakerIds
    ) {}
}
