package com.events.platform.ai.config;

import com.events.platform.ai.client.LlmClient;
import com.events.platform.ai.client.MockLlmClient;
import com.events.platform.ai.client.OpenAiClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AiProperties.class)
public class AiConfig {

    @Bean
    public LlmClient llmClient(AiProperties props, ObjectMapper mapper) {
        if (!props.isEnabled() || "mock".equalsIgnoreCase(props.getProvider())) {
            return new MockLlmClient();
        }
        return new OpenAiClient(props, mapper, new MockLlmClient());
    }
}
