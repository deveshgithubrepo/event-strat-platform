package com.events.platform.ai.service;

import com.events.platform.ai.client.LlmClient;
import com.events.platform.ai.dto.AiDtos;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ContentGenerationService {

    private final LlmClient llm;

    public AiDtos.GeneratedEmail generateEmail(AiDtos.EmailGenerateRequest req) {
        String reply = llm.complete(List.of(
                LlmClient.Message.system("""
                        You are an expert event marketer. Write concise, friendly emails.
                        Always return EXACTLY two sections, separated by a single line "---":
                        - First line: a subject line, max 70 chars, no quotes.
                        - Then "---"
                        - Then the email body in plain text (no markdown), 2-4 short paragraphs.
                        Use {{firstName}} as a personalization token where appropriate.
                        """),
                LlmClient.Message.user("""
                        Purpose: %s
                        Audience: %s
                        Tone: %s
                        Key points:
                        %s
                        """.formatted(
                        req.purpose(),
                        req.audience() == null ? "registered attendees" : req.audience(),
                        req.tone() == null ? "warm, professional" : req.tone(),
                        req.keyPoints() == null ? "(none provided)" : req.keyPoints()
                ))
        ));

        // Split on the "---" separator
        String[] parts = reply.split("(?m)^---\\s*$", 2);
        if (parts.length == 2) {
            return new AiDtos.GeneratedEmail(parts[0].trim(), parts[1].trim());
        }
        // Fallback parse: first line = subject, rest = body
        int nl = reply.indexOf('\n');
        if (nl < 0) return new AiDtos.GeneratedEmail(reply.trim(), "");
        return new AiDtos.GeneratedEmail(reply.substring(0, nl).trim(), reply.substring(nl).trim());
    }

    public AiDtos.GeneratedText polishSessionDescription(AiDtos.SessionDescriptionRequest req) {
        String reply = llm.complete(List.of(
                LlmClient.Message.system("""
                        You write conference session descriptions for the event website.
                        2-3 sentences. Highlight value to the attendee. No fluff. No emojis.
                        """),
                LlmClient.Message.user("""
                        Title: %s
                        Track: %s
                        Speakers: %s
                        Draft (may be empty):
                        %s
                        """.formatted(
                        req.title(),
                        req.track() == null ? "(unspecified)" : req.track(),
                        req.speakerNames() == null ? "(unspecified)" : req.speakerNames(),
                        req.draft() == null ? "" : req.draft()
                ))
        ));
        return new AiDtos.GeneratedText(reply);
    }

    public AiDtos.GeneratedText generateBio(AiDtos.BioRequest req) {
        String reply = llm.complete(List.of(
                LlmClient.Message.system("""
                        You write short professional speaker bios. 50-80 words. Third person. No emojis.
                        """),
                LlmClient.Message.user("""
                        Name: %s
                        Role: %s
                        Company: %s
                        Highlights:
                        %s
                        """.formatted(
                        req.name(),
                        req.roleTitle() == null ? "(unspecified)" : req.roleTitle(),
                        req.company() == null ? "(unspecified)" : req.company(),
                        req.highlights() == null ? "(none)" : req.highlights()
                ))
        ));
        return new AiDtos.GeneratedText(reply);
    }
}
