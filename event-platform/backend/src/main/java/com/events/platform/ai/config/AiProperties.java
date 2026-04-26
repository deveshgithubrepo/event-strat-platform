package com.events.platform.ai.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.ai")
@Getter
@Setter
public class AiProperties {

    private boolean enabled = true;
    private String provider = "openai";   // "openai" or "mock"
    private final OpenAi openai = new OpenAi();

    @Getter @Setter
    public static class OpenAi {
        private String apiKey = "";
        private String baseUrl = "https://api.openai.com/v1";
        private String model = "gpt-4o-mini";
        private int timeoutSeconds = 30;
        private double temperature = 0.7;
        private int maxTokens = 800;
    }
}
