package com.events.platform.ai.service;

import com.events.platform.ai.client.LlmClient;
import com.events.platform.ai.dto.AiDtos;
import com.events.platform.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatAssistantService {

    private static final String SYSTEM_PROMPT = """
            You are the on-site assistant for an enterprise Event Management Platform.
            Help attendees navigate the event: agenda, networking, booths, sessions, travel.
            Be concise and practical. If you don't know something specific to this event,
            say so and suggest where the user can find it (Agenda tab, Network tab, etc.).
            """;

    private final LlmClient llm;

    public AiDtos.ChatResponse chat(User caller, AiDtos.ChatRequest req) {
        List<LlmClient.Message> messages = new ArrayList<>();
        messages.add(LlmClient.Message.system(SYSTEM_PROMPT
                + "\nThe current user is: "
                + (caller == null ? "(anonymous)" : caller.fullName() + " <" + caller.getEmail() + ">")));

        if (req.history() != null) {
            for (AiDtos.ChatTurn t : req.history()) {
                LlmClient.Role role = switch (t.role().toLowerCase()) {
                    case "assistant", "ai" -> LlmClient.Role.ASSISTANT;
                    case "system" -> LlmClient.Role.SYSTEM;
                    default -> LlmClient.Role.USER;
                };
                messages.add(new LlmClient.Message(role, t.content()));
            }
        }
        messages.add(LlmClient.Message.user(req.message()));

        String reply = llm.complete(messages);
        return new AiDtos.ChatResponse(reply, llm.isLive());
    }
}
