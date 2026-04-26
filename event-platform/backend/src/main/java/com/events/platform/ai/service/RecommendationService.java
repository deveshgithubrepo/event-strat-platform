package com.events.platform.ai.service;

import com.events.platform.ai.dto.AiDtos;
import com.events.platform.attendee.entity.AttendeeProfile;
import com.events.platform.attendee.repository.AgendaItemRepository;
import com.events.platform.attendee.repository.AttendeeProfileRepository;
import com.events.platform.conference.entity.Session;
import com.events.platform.conference.entity.SessionStatus;
import com.events.platform.conference.repository.SessionRepository;
import com.events.platform.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Heuristic recommendation engine. Cheap to run, doesn't call the LLM.
 * Could be augmented later by passing the candidate set to the LLM for re-ranking.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RecommendationService {

    private final SessionRepository sessionRepository;
    private final AttendeeProfileRepository profileRepository;
    private final AgendaItemRepository agendaRepository;

    public List<AiDtos.SessionRecommendation> recommendSessions(User user, int limit) {
        AttendeeProfile profile = profileRepository.findByUserId(user.getId()).orElse(null);
        Set<String> interests = profile == null ? Set.of()
                : profile.getInterests().stream().map(String::toLowerCase).collect(Collectors.toSet());

        Set<Long> alreadyBookmarked = agendaRepository.findByUserIdOrderByBookmarkedAtDesc(user.getId()).stream()
                .map(a -> a.getSession().getId())
                .collect(Collectors.toSet());

        Instant now = Instant.now();
        List<Session> candidates = sessionRepository.findAll().stream()
                .filter(s -> s.getStatus() == SessionStatus.SCHEDULED)
                .filter(s -> !alreadyBookmarked.contains(s.getId()))
                .filter(s -> s.getStartsAt().isAfter(now))
                .toList();

        List<Scored> scored = new ArrayList<>();
        for (Session s : candidates) {
            int score = scoreSession(s, interests);
            String reason = buildReason(s, interests);
            scored.add(new Scored(s, score, reason));
        }
        scored.sort(Comparator.<Scored>comparingInt(x -> x.score).reversed()
                .thenComparing(x -> x.session.getStartsAt()));

        return scored.stream().limit(limit).map(x ->
                AiDtos.SessionRecommendation.builder()
                        .sessionId(x.session.getId())
                        .title(x.session.getTitle())
                        .trackName(x.session.getTrack() == null ? null : x.session.getTrack().getName())
                        .startsAt(x.session.getStartsAt().toString())
                        .score(x.score)
                        .reason(x.reason)
                        .build()
        ).toList();
    }

    public List<AiDtos.ConnectionRecommendation> recommendConnections(User user, int limit) {
        AttendeeProfile mine = profileRepository.findByUserId(user.getId()).orElse(null);
        if (mine == null) return List.of();
        Set<String> myInterests = mine.getInterests().stream().map(String::toLowerCase).collect(Collectors.toSet());

        Long orgId = mine.getOrganization() == null ? null : mine.getOrganization().getId();

        List<AttendeeProfile> all = profileRepository.searchDirectory("", orgId);
        if (all.isEmpty()) {
            // fallback when search returns nothing for empty 'q'
            all = profileRepository.findAll();
        }

        List<ConnectionScore> scored = new ArrayList<>();
        for (AttendeeProfile other : all) {
            if (other.getUser().getId().equals(user.getId())) continue;
            if (!other.isAllowNetworking()) continue;

            Set<String> theirInterests = other.getInterests().stream().map(String::toLowerCase).collect(Collectors.toSet());
            Set<String> shared = new HashSet<>(myInterests);
            shared.retainAll(theirInterests);

            int score = shared.size() * 25;
            // small boost when their lookingFor matches my interests
            for (String tag : other.getLookingFor()) {
                if (myInterests.contains(tag.toLowerCase())) score += 10;
            }
            // small boost for same company/location
            if (mine.getCompany() != null && mine.getCompany().equalsIgnoreCase(other.getCompany())) score += 5;
            if (mine.getLocation() != null && mine.getLocation().equalsIgnoreCase(other.getLocation())) score += 5;

            String reason = shared.isEmpty()
                    ? "Active in the directory"
                    : "Shared interests: " + String.join(", ", shared);

            scored.add(new ConnectionScore(other, score, reason, new ArrayList<>(shared)));
        }

        scored.sort(Comparator.<ConnectionScore>comparingInt(x -> x.score).reversed());
        return scored.stream().limit(limit).map(x ->
                AiDtos.ConnectionRecommendation.builder()
                        .userId(x.profile.getUser().getId())
                        .name(x.profile.getUser().fullName())
                        .headline(x.profile.getHeadline())
                        .company(x.profile.getCompany())
                        .score(x.score)
                        .reason(x.reason)
                        .sharedInterests(x.sharedInterests)
                        .build()
        ).toList();
    }

    private int scoreSession(Session s, Set<String> interests) {
        if (interests.isEmpty()) return 1;
        String haystack = (s.getTitle() + " " + (s.getDescription() == null ? "" : s.getDescription())
                + " " + (s.getTrack() == null ? "" : s.getTrack().getName())).toLowerCase();
        int score = 0;
        for (String i : interests) {
            if (haystack.contains(i)) score += 20;
        }
        return score;
    }

    private String buildReason(Session s, Set<String> interests) {
        String haystack = (s.getTitle() + " " + (s.getDescription() == null ? "" : s.getDescription())).toLowerCase();
        List<String> hits = interests.stream().filter(haystack::contains).toList();
        if (hits.isEmpty()) {
            return s.getTrack() == null ? "Recommended" : "In track: " + s.getTrack().getName();
        }
        return "Matches your interest in " + String.join(", ", hits);
    }

    private record Scored(Session session, int score, String reason) {}
    private record ConnectionScore(AttendeeProfile profile, int score, String reason, List<String> sharedInterests) {}
}
