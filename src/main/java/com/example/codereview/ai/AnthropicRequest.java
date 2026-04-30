package com.example.codereview.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class AnthropicRequest {
    private String model;
    private String system;
    private List<AiMessage> messages;
    private Integer max_tokens;
    private Double temperature;
}
