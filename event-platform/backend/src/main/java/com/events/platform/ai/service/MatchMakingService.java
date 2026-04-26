package com.events.platform.ai.service;

import com.events.platform.ai.client.LlmClient;
import com.events.platform.ai.dto.AiDtos;
import com.events.platform.attendee.entity.AttendeeProfile;
import com.events.platform.attendee.repository.AttendeeProfileRepository;
import com.events.platform.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MatchMakingService {

    private final AttendeeProfileRepository profileRepository;
    private final LlmClient llm;

    public AiDtos.MatchScore match(Long userIdA, Long userIdB) {
        AttendeeProfile a = profileRepository.findByUserId(userIdA)
                .orElseThrow(() -> new ResourceNotFoundException("AttendeeProfile", userIdA));
        AttendeeProfile b = profileRepository.findByUserId(userIdB)
                .orElseThrow(() -> new ResourceNotFoundException("AttendeeProfile", userIdB));

        Set<String> aInterests = a.getInterests().stream().map(String::toLowerCase).collect(Collectors.toSet());
        Set<String> bInterests = b.getInterests().stream().map(String::toLowerCase).collect(Collectors.toSet());
        Set<String> shared = new HashSet<>(aInterests);
        shared.retainAll(bInterests);

        int score = Math.min(100, shared.size() * 20);
        if (a.getCompany() != null && a.getCompany().equalsIgnoreCase(b.getCompany())) score = Math.min(100, score + 10);
        if (a.getLocation() != null && a.getLocation().equalsIgnoreCase(b.getLocation())) score = Math.min(100, score + 5);
        for (String t : a.getLookingFor()) if (bInterests.contains(t.toLowerCase())) score = Math.min(100, score + 5);
        for (String t : b.getLookingFor()) if (aInterests.contains(t.toLowerCase())) score = Math.min(100, score + 5);

        // LLM-generated summary + conversation starters
        String prompt = """
                Given these two attendee profiles, write:
                1) A one-sentence summary of why they might want to meet.
                2) Three short conversation starter questions, one per line, prefixed with "- ".
                Keep it under 120 words total.

                Person A: %s, %s%s, interests: %s, looking for: %s
                Person B: %s, %s%s, interests: %s, looking for: %s
                """.formatted(
                a.getUser().fullName(),
                a.getRoleTitle() == null ? "" : a.getRoleTitle(),
                a.getCompany() == null ? "" : " at " + a.getCompany(),
                a.getInterests(), a.getLookingFor(),
                b.getUser().fullName(),
                b.getRoleTitle() == null ? "" : b.getRoleTitle(),
                b.getCompany() == null ? "" : " at " + b.getCompany(),
                b.getInterests(), b.getLookingFor()
        );

        String reply = llm.complete(List.of(
                LlmClient.Message.system("You facilitate professional networking at conferences."),
                LlmClient.Message.user(prompt)
        ));

        // Heuristic split: first line = summary, lines starting with - are starters
        String summary = reply.lines().findFirst().orElse(reply).replaceFirst("^[0-9]+[).]?\\s*", "").trim();
        List<String> starters = reply.lines()
                .filter(l -> l.trim().startsWith("- ") || l.trim().startsWith("• "))
                .map(l -> l.replaceFirst("^[-•]\\s*", "").trim())
                .toList();
        if (starters.isEmpty()) {
            starters = shared.isEmpty()
                    ? List.of("What brings you to the event?", "What are you working on this quarter?", "Any sessions you're excited about?")
                    : shared.stream().limit(3).map(s -> "What's your take on " + s + "?").toList();
        }

        return AiDtos.MatchScore.builder()
                .userIdA(userIdA).userIdB(userIdB).score(score)
                .summary(summary)
                .sharedInterests(new ArrayList<>(shared))
                .conversationStarters(starters)
                .build();
    }
}
