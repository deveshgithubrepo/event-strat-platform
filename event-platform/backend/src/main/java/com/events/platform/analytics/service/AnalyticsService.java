package com.events.platform.analytics.service;

import com.events.platform.analytics.dto.AnalyticsDtos;
import com.events.platform.attendee.repository.AgendaItemRepository;
import com.events.platform.attendee.repository.ChatMessageRepository;
import com.events.platform.attendee.repository.MeetingRequestRepository;
import com.events.platform.conference.entity.SessionStatus;
import com.events.platform.conference.repository.AbstractRepository;
import com.events.platform.conference.repository.SessionRepository;
import com.events.platform.conference.repository.SpeakerRepository;
import com.events.platform.exhibitor.entity.BookingStatus;
import com.events.platform.exhibitor.entity.PaymentStatus;
import com.events.platform.exhibitor.repository.BoothBookingRepository;
import com.events.platform.exhibitor.repository.BoothRepository;
import com.events.platform.exhibitor.repository.ExhibitorRepository;
import com.events.platform.exhibitor.repository.PaymentRepository;
import com.events.platform.form.repository.FormSubmissionRepository;
import com.events.platform.ops.entity.StaffTask;
import com.events.platform.ops.repository.AccessLogRepository;
import com.events.platform.ops.repository.StaffTaskRepository;
import com.events.platform.user.entity.RoleType;
import com.events.platform.user.entity.User;
import com.events.platform.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnalyticsService {

    private final UserRepository userRepository;
    private final ExhibitorRepository exhibitorRepository;
    private final BoothRepository boothRepository;
    private final BoothBookingRepository boothBookingRepository;
    private final PaymentRepository paymentRepository;
    private final SessionRepository sessionRepository;
    private final SpeakerRepository speakerRepository;
    private final AbstractRepository abstractRepository;
    private final FormSubmissionRepository formSubmissionRepository;
    private final AgendaItemRepository agendaItemRepository;
    private final MeetingRequestRepository meetingRequestRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final StaffTaskRepository staffTaskRepository;
    private final AccessLogRepository accessLogRepository;

    public AnalyticsDtos.Overview overview() {
        var users = userRepository.findAll();
        long totalUsers = users.size();
        long totalAttendees = countByRole(users, RoleType.ATTENDEE);
        long totalSpeakers = speakerRepository.count();
        long totalExhibitors = exhibitorRepository.count();
        long totalSessions = sessionRepository.count();

        long bookedBooths = boothBookingRepository.findAll().stream()
                .filter(b -> b.getStatus() == BookingStatus.RESERVED || b.getStatus() == BookingStatus.PAID)
                .count();
        long openTasks = staffTaskRepository.findAll().stream()
                .filter(t -> t.getStatus() == StaffTask.Status.TODO || t.getStatus() == StaffTask.Status.IN_PROGRESS)
                .count();
        long unreadMessages = chatMessageRepository.findAll().stream()
                .filter(m -> m.getReadAt() == null).count();
        long submissions = formSubmissionRepository.count();

        return AnalyticsDtos.Overview.builder()
                .totalUsers(totalUsers).totalAttendees(totalAttendees)
                .totalExhibitors(totalExhibitors).totalSpeakers(totalSpeakers)
                .totalSessions(totalSessions).bookedBooths(bookedBooths)
                .openTasks(openTasks).unreadMessages(unreadMessages)
                .submissions(submissions)
                .revenue(revenueSummary())
                .build();
    }

    public AnalyticsDtos.RevenueSummary revenueSummary() {
        long captured = 0, pending = 0, refunded = 0;
        long capturedCount = 0, pendingCount = 0;
        String currency = "USD";
        for (var p : paymentRepository.findAll()) {
            currency = p.getCurrency();
            switch (p.getStatus()) {
                case CAPTURED -> { captured += p.getAmountCents(); capturedCount++; }
                case INITIATED -> { pending += p.getAmountCents(); pendingCount++; }
                case REFUNDED -> refunded += p.getAmountCents();
                case FAILED -> { /* ignore */ }
            }
        }
        return AnalyticsDtos.RevenueSummary.builder()
                .capturedCents(captured).pendingCents(pending).refundedCents(refunded)
                .currency(currency).capturedCount(capturedCount).pendingCount(pendingCount)
                .build();
    }

    public AnalyticsDtos.TimeSeries registrationsByDay(int days) {
        Instant since = LocalDate.now().minusDays(days - 1).atStartOfDay().toInstant(ZoneOffset.UTC);
        Map<LocalDate, Long> bucket = new TreeMap<>();
        for (int i = 0; i < days; i++) bucket.put(LocalDate.now().minusDays(days - 1 - i), 0L);
        for (User u : userRepository.findAll()) {
            if (u.getCreatedAt() == null || u.getCreatedAt().isBefore(since)) continue;
            LocalDate d = u.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate();
            bucket.computeIfPresent(d, (k, v) -> v + 1);
        }
        return AnalyticsDtos.TimeSeries.builder()
                .label("registrations")
                .points(bucket.entrySet().stream()
                        .map(e -> AnalyticsDtos.TimeSeriesPoint.builder().date(e.getKey()).count(e.getValue()).build())
                        .toList())
                .build();
    }

    public AnalyticsDtos.TimeSeries paymentsByDay(int days) {
        Instant since = LocalDate.now().minusDays(days - 1).atStartOfDay().toInstant(ZoneOffset.UTC);
        Map<LocalDate, Long> bucket = new TreeMap<>();
        for (int i = 0; i < days; i++) bucket.put(LocalDate.now().minusDays(days - 1 - i), 0L);
        for (var p : paymentRepository.findAll()) {
            if (p.getStatus() != PaymentStatus.CAPTURED || p.getCapturedAt() == null) continue;
            if (p.getCapturedAt().isBefore(since)) continue;
            LocalDate d = p.getCapturedAt().atZone(ZoneOffset.UTC).toLocalDate();
            bucket.computeIfPresent(d, (k, v) -> v + p.getAmountCents());
        }
        return AnalyticsDtos.TimeSeries.builder()
                .label("payments_captured_cents")
                .points(bucket.entrySet().stream()
                        .map(e -> AnalyticsDtos.TimeSeriesPoint.builder().date(e.getKey()).count(e.getValue()).build())
                        .toList())
                .build();
    }

    public List<AnalyticsDtos.TopItem> topSessionsByBookmarks(int limit) {
        var allAgenda = agendaItemRepository.findAll();
        Map<Long, List<com.events.platform.attendee.entity.AgendaItem>> byId = allAgenda.stream()
                .collect(Collectors.groupingBy(a -> a.getSession().getId()));
        return byId.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue().size(), a.getValue().size()))
                .limit(limit)
                .map(e -> {
                    var sample = e.getValue().get(0);
                    return AnalyticsDtos.TopItem.builder()
                            .label(sample.getSession().getTitle())
                            .value(e.getValue().size())
                            .secondary(sample.getSession().getTrack() == null
                                    ? null : sample.getSession().getTrack().getName())
                            .build();
                })
                .toList();
    }

    public List<AnalyticsDtos.TopItem> sessionsByTrack() {
        var sessions = sessionRepository.findAll();
        Map<String, Long> byTrack = sessions.stream()
                .filter(s -> s.getStatus() == SessionStatus.SCHEDULED || s.getStatus() == SessionStatus.COMPLETED)
                .collect(Collectors.groupingBy(
                        s -> s.getTrack() == null ? "(no track)" : s.getTrack().getName(),
                        Collectors.counting()));
        return byTrack.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .map(e -> AnalyticsDtos.TopItem.builder().label(e.getKey()).value(e.getValue()).build())
                .toList();
    }

    public AnalyticsDtos.EngagementSummary engagement() {
        long msgs = chatMessageRepository.count();
        var requests = meetingRequestRepository.findAll();
        long mr = requests.size();
        long accepted = requests.stream()
                .filter(r -> r.getStatus() == com.events.platform.attendee.entity.MeetingRequest.Status.ACCEPTED)
                .count();
        long bookmarks = agendaItemRepository.count();
        long subs = formSubmissionRepository.count();
        long scans = accessLogRepository.count();
        return AnalyticsDtos.EngagementSummary.builder()
                .messagesSent(msgs).meetingRequests(mr).acceptedConnections(accepted)
                .agendaBookmarks(bookmarks).formSubmissions(subs).accessScans(scans)
                .build();
    }

    public List<AnalyticsDtos.FunnelStep> registrationFunnel() {
        var users = userRepository.findAll();
        long total = users.size();
        long withProfile = users.stream().filter(u -> u.getFirstName() != null || u.getLastName() != null).count();
        long withBookmarks = users.stream()
                .filter(u -> agendaItemRepository.findByUserIdOrderByBookmarkedAtDesc(u.getId()).size() > 0)
                .count();
        long checkedIn = accessLogRepository.findAll().stream()
                .filter(l -> l.isGranted())
                .map(l -> l.getQrToken())
                .distinct()
                .count();
        return List.of(
                AnalyticsDtos.FunnelStep.builder().label("Registered").count(total).build(),
                AnalyticsDtos.FunnelStep.builder().label("Profile completed").count(withProfile).build(),
                AnalyticsDtos.FunnelStep.builder().label("Bookmarked a session").count(withBookmarks).build(),
                AnalyticsDtos.FunnelStep.builder().label("Checked in on-site").count(checkedIn).build()
        );
    }

    private long countByRole(List<User> users, RoleType role) {
        return users.stream()
                .filter(u -> u.getRoles().stream().anyMatch(r -> r.getName() == role))
                .count();
    }

    // Suppress unused warning — kept for future per-day extensions
    @SuppressWarnings("unused")
    private long daysBetween(Instant a, Instant b) {
        return ChronoUnit.DAYS.between(a, b);
    }

    // Suppress unused — boothRepository may be used for booth occupancy in future
    @SuppressWarnings("unused")
    long unusedBoothCount() { return boothRepository.count(); }

    // Suppress unused — abstractRepository may be used for review pipeline analytics in future
    @SuppressWarnings("unused")
    long unusedAbstractCount() { return abstractRepository.count(); }
}
