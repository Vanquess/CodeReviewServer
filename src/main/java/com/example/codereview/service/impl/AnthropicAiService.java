package com.example.codereview.service.impl;

import com.example.codereview.ai.AiMessage;
import com.example.codereview.ai.AnthropicRequest;
import com.example.codereview.ai.AnthropicResponse;
import com.example.codereview.config.AiConfig;
import com.example.codereview.service.AiService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnthropicAiService implements AiService {
    
    private final AiConfig aiConfig;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public String analyzeCode(String code, String language) throws Exception {
        String prompt = buildAnalysisPrompt(code, language);
        
        AnthropicRequest request = AnthropicRequest.builder()
                .model(aiConfig.getModel())
                .system("你是一名专业的代码审查工具，使用SonarQube标准进行代码质量分析。")
                .messages(Collections.singletonList(
                        AiMessage.builder().role("user").content(prompt).build()
                ))
                .max_tokens(4096)
                .temperature(0.3)
                .build();
        
        String jsonBody = objectMapper.writeValueAsString(request);
        RequestBody body = RequestBody.create(jsonBody, MediaType.parse("application/json"));
        
        Request.Builder requestBuilder = new Request.Builder()
                .url(aiConfig.getUrl())
                .post(body)
                .addHeader("Content-Type", "application/json")
                .addHeader("anthropic-version", "2023-06-01");
        
        if (aiConfig.getApiKey() != null && !aiConfig.getApiKey().isEmpty()) {
            requestBuilder.addHeader("x-api-key", aiConfig.getApiKey());
        }
        
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(aiConfig.getTimeout(), TimeUnit.MILLISECONDS)
                .readTimeout(aiConfig.getTimeout(), TimeUnit.MILLISECONDS)
                .writeTimeout(aiConfig.getTimeout(), TimeUnit.MILLISECONDS)
                .build();
        
        try (Response response = client.newCall(requestBuilder.build()).execute()) {
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null ? response.body().string() : "No error body";
                throw new RuntimeException("AI API call failed: " + response.code() + ", Error: " + errorBody);
            }
            
            ResponseBody responseBody = response.body();
            if (responseBody == null) {
                throw new RuntimeException("AI API returned empty response");
            }
            
            String responseJson = responseBody.string();
            AnthropicResponse anthropicResponse = objectMapper.readValue(responseJson, AnthropicResponse.class);
            
            if (anthropicResponse.getContent() != null && !anthropicResponse.getContent().isEmpty()) {
                return anthropicResponse.getContent().get(0).getText();
            }
            
            throw new RuntimeException("No content in AI response");
        }
    }

    @Override
    public String testConnection() throws Exception {
        log.info("Testing Anthropic AI service at: {}", aiConfig.getUrl());
        
        AnthropicRequest request = AnthropicRequest.builder()
                .model(aiConfig.getModel())
                .messages(Collections.singletonList(
                        AiMessage.builder().role("user").content("你好，请回复'测试成功'").build()
                ))
                .max_tokens(100)
                .temperature(0.3)
                .build();
        
        String jsonBody = objectMapper.writeValueAsString(request);
        RequestBody body = RequestBody.create(jsonBody, MediaType.parse("application/json"));
        
        Request.Builder requestBuilder = new Request.Builder()
                .url(aiConfig.getUrl())
                .post(body)
                .addHeader("Content-Type", "application/json")
                .addHeader("anthropic-version", "2023-06-01");
        
        if (aiConfig.getApiKey() != null && !aiConfig.getApiKey().isEmpty()) {
            requestBuilder.addHeader("x-api-key", aiConfig.getApiKey());
        }
        
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(aiConfig.getTimeout(), TimeUnit.MILLISECONDS)
                .readTimeout(aiConfig.getTimeout(), TimeUnit.MILLISECONDS)
                .writeTimeout(aiConfig.getTimeout(), TimeUnit.MILLISECONDS)
                .build();
        
        long startTime = System.currentTimeMillis();
        
        try (Response response = client.newCall(requestBuilder.build()).execute()) {
            long endTime = System.currentTimeMillis();
            long latency = endTime - startTime;
            
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null ? response.body().string() : "No error body";
                throw new RuntimeException("AI API call failed: " + response.code() + ", Error: " + errorBody);
            }
            
            ResponseBody responseBody = response.body();
            if (responseBody == null) {
                throw new RuntimeException("AI API returned empty response");
            }
            
            String responseJson = responseBody.string();
            AnthropicResponse anthropicResponse = objectMapper.readValue(responseJson, AnthropicResponse.class);
            
            String result;
            if (anthropicResponse.getContent() != null && !anthropicResponse.getContent().isEmpty()) {
                result = anthropicResponse.getContent().get(0).getText();
            } else {
                throw new RuntimeException("No content in AI response");
            }
            
            return String.format("测试成功！\n服务地址：%s\n延迟：%dms\n模型：%s\n响应内容：%s",
                    aiConfig.getUrl(), latency, aiConfig.getModel(), result);
        }
    }
    
    private String buildAnalysisPrompt(String code, String language) {
        return """
                请作为一名资深代码审查专家，基于SonarQube代码质量标准，分析以下%s代码：
                
                代码内容：
                %s
                
                请按照以下格式输出分析结果：
                1. 漏洞(Vulnerability)：安全相关的问题
                2. 缺陷(Bug)：逻辑错误或运行时异常
                3. 代码异味(Code Smell)：可维护性问题
                4. 安全热点(Security Hotspot)：潜在的安全风险
                
                对于每个问题，请提供：
                - 严重程度（BLOCKER/CRITICAL/MAJOR/MINOR/INFO）
                - 问题描述
                - 代码位置（行号）
                - 修复建议
                
                请用JSON格式输出结果。
                """.formatted(language, code);
    }
}
