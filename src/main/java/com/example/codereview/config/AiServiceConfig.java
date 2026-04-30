package com.example.codereview.config;

import com.example.codereview.service.AiService;
import com.example.codereview.service.impl.AnthropicAiService;
import com.example.codereview.service.impl.OpenAiCompatibleAiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class AiServiceConfig {

    private final AiConfig aiConfig;
    private final OpenAiCompatibleAiService openAiCompatibleAiService;
    private final AnthropicAiService anthropicAiService;

    @Bean
    @Primary
    public AiService aiService() {
        String provider = aiConfig.getProvider().toLowerCase();
        log.info("Initializing AI service with provider: {}", provider);
        
        return switch (provider) {
            case "openai", "openai-compatible" -> openAiCompatibleAiService;
            case "anthropic" -> anthropicAiService;
            default -> throw new IllegalArgumentException("Unsupported AI provider: " + provider);
        };
    }
}
