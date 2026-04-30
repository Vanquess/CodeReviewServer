package com.example.codereview.service;

public interface AiService {
    String analyzeCode(String code, String language) throws Exception;
    String testConnection() throws Exception;
}
