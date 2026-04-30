package com.example.codereview.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "code-review.ai")
public class AiConfig {
    private String provider = "openai-compatible";
    private String url;
    private String apiKey;
    private String model;
    private Integer timeout = 60000;
}
