package com.example.codereview.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class CodexService {

    private final OkHttpClient client;
    private final String codexUrl;
    private final String apiKey;
    private final ObjectMapper objectMapper;

    public CodexService(@Value("${code-review.codex.url:http://localhost:8000/v1/chat/completions}") String codexUrl,
                       @Value("${code-review.codex.api-key:}") String apiKey,
                       @Value("${code-review.codex.timeout:60000}") int timeout) {
        this.codexUrl = codexUrl;
        this.apiKey = apiKey;
        this.client = new OkHttpClient.Builder()
                .connectTimeout(timeout, TimeUnit.MILLISECONDS)
                .readTimeout(timeout, TimeUnit.MILLISECONDS)
                .writeTimeout(timeout, TimeUnit.MILLISECONDS)
                .build();
        this.objectMapper = new ObjectMapper();
    }

    public String analyzeCode(String code, String language) throws Exception {
        String prompt = buildAnalysisPrompt(code, language);
        
        String jsonBody = buildRequestBody(prompt);
        
        RequestBody body = RequestBody.create(jsonBody, MediaType.parse("application/json"));
        
        Request.Builder requestBuilder = new Request.Builder()
                .url(codexUrl)
                .post(body);
        
        if (apiKey != null && !apiKey.isEmpty()) {
            requestBuilder.addHeader("Authorization", "Bearer " + apiKey);
        }
        
        Request request = requestBuilder.build();
        
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new RuntimeException("Codex API call failed: " + response.code());
            }
            
            ResponseBody responseBody = response.body();
            if (responseBody == null) {
                throw new RuntimeException("Codex API returned empty response");
            }
            
            String responseJson = responseBody.string();
            return parseResponse(responseJson);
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

    private String buildRequestBody(String prompt) throws Exception {
        return objectMapper.writeValueAsString(new Object() {
            public final String model = "gpt-4";
            public final Object[] messages = {
                new Object() {
                    public final String role = "system";
                    public final String content = "你是一名专业的代码审查工具，使用SonarQube标准进行代码质量分析。";
                },
                new Object() {
                    public final String role = "user";
                    public final String content = prompt;
                }
            };
            public final double temperature = 0.3;
            public final int max_tokens = 4096;
        });
    }

    private String parseResponse(String responseJson) throws Exception {
        JsonNode root = objectMapper.readTree(responseJson);
        JsonNode choices = root.get("choices");
        if (choices != null && choices.isArray() && choices.size() > 0) {
            JsonNode message = choices.get(0).get("message");
            if (message != null) {
                return message.get("content").asText();
            }
        }
        return responseJson;
    }
}