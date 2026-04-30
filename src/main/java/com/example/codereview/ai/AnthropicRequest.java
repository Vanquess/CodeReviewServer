package com.example.codereview.ai;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnthropicRequest {
    private String model;
    private String system;
    private List<AiMessage> messages;
    private Integer max_tokens;
    private Double temperature;
}
