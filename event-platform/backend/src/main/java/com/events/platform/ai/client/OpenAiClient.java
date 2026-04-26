package com.events.platform.ai.client;

import com.events.platform.ai.config.AiProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

@Slf4j
public class OpenAiClient implements LlmClient {

    private final AiProperties props;
    private final ObjectMapper mapper;
    private final HttpClient http;
    private final LlmClient fallback;

    public OpenAiClient(AiProperties props, ObjectMapper mapper, LlmClient fallback) {
        this.props = props;
        this.mapper = mapper;
        this.fallback = fallback;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(props.getOpenai().getTimeoutSeconds()))
                .build();
    }

    @Override
    public boolean isLive() {
        var key = props.getOpenai().getApiKey();
        return key != null && !key.isBlank();
    }

    @Override
    public String complete(List<Message> messages) {
        if (!isLive()) {
            return fallback.complete(messages);
        }

        try {
            ObjectNode root = mapper.createObjectNode();
            root.put("model", props.getOpenai().getModel());
            root.put("temperature", props.getOpenai().getTemperature());
            root.put("max_tokens", props.getOpenai().getMaxTokens());

            ArrayNode arr = root.putArray("messages");
            for (Message m : messages) {
                ObjectNode mm = arr.addObject();
                mm.put("role", switch (m.role()) {
                    case SYSTEM -> "system";
                    case USER -> "user";
                    case ASSISTANT -> "assistant";
                });
                mm.put("content", m.content() == null ? "" : m.content());
            }

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(props.getOpenai().getBaseUrl() + "/chat/completions"))
                    .timeout(Duration.ofSeconds(props.getOpenai().getTimeoutSeconds()))
                    .header("Authorization", "Bearer " + props.getOpenai().getApiKey())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(root)))
                    .build();

            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());

            if (res.statusCode() / 100 != 2) {
                log.warn("OpenAI API non-2xx ({}): {}", res.statusCode(), res.body());
                return fallback.complete(messages);
            }

            JsonNode body = mapper.readTree(res.body());
            JsonNode choice = body.path("choices").path(0).path("message").path("content");
            if (choice.isMissingNode() || choice.isNull()) {
                log.warn("OpenAI response missing content: {}", body);
                return fallback.complete(messages);
            }
            return choice.asText("").trim();

        } catch (Exception ex) {
            log.warn("OpenAI call failed ({}). Falling back to mock.", ex.getMessage());
            return fallback.complete(messages);
        }
    }
}
