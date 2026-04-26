package com.events.platform.ai.client;

import java.util.List;

/**
 * Stub implementation used when no API key is configured. Returns deterministic-looking
 * responses based on the most recent user/system input so the platform stays usable for demos.
 */
public class MockLlmClient implements LlmClient {

    @Override
    public String complete(List<Message> messages) {
        String lastUser = messages.stream()
                .filter(m -> m.role() == Role.USER)
                .reduce((a, b) -> b)
                .map(Message::content)
                .orElse("");
        String hint = lastUser.length() > 80 ? lastUser.substring(0, 80) + "…" : lastUser;
        if (hint.isBlank()) {
            return "I'm running in demo mode (no OPENAI_API_KEY set). Set the key to get real AI responses.";
        }
        return "[mock] I would respond to: \"" + hint
                + "\". Set OPENAI_API_KEY to enable live responses.";
    }

    @Override
    public boolean isLive() {
        return false;
    }
}
