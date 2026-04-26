package com.events.platform.ai.client;

import java.util.List;

public interface LlmClient {

    enum Role { SYSTEM, USER, ASSISTANT }

    record Message(Role role, String content) {
        public static Message system(String c) { return new Message(Role.SYSTEM, c); }
        public static Message user(String c) { return new Message(Role.USER, c); }
        public static Message assistant(String c) { return new Message(Role.ASSISTANT, c); }
    }

    /** Returns the assistant's reply text. Implementations may fall back to a stub when no API key is configured. */
    String complete(List<Message> messages);

    /** Whether the client is currently backed by a real provider (vs a mock). */
    boolean isLive();
}
