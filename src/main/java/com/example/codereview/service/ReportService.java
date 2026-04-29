package com.example.codereview.service;

import com.example.codereview.entity.AnalysisResult;
import com.example.codereview.entity.Issue;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportService {

    private final TemplateEngine templateEngine;

    @Value("${code-review.output.base-path:./analysis-results}")
    private String basePath;

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .enable(SerializationFeature.INDENT_OUTPUT);

    public String saveReport(AnalysisResult result) throws IOException {
        String repoName = extractRepoName(result.getRepositoryUrl());
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        
        Path repoDir = Paths.get(basePath, repoName);
        Path resultDir = Paths.get(repoDir.toString(), timestamp);
        
        Files.createDirectories(resultDir);
        
        String htmlContent = generateHtmlReport(result);
        Path htmlFile = resultDir.resolve("index.html");
        Files.writeString(htmlFile, htmlContent);
        
        Path jsonFile = resultDir.resolve("result.json");
        Files.writeString(jsonFile, objectMapper.writeValueAsString(result));
        
        log.info("Report saved to: {}", resultDir);
        return resultDir.toString();
    }

    private String generateHtmlReport(AnalysisResult result) {
        Context context = new Context();
        context.setVariable("result", result);
        context.setVariable("severityStats", getSeverityStats(result));
        context.setVariable("categoryStats", getCategoryStats(result));
        context.setVariable("highPriorityIssues", getHighPriorityIssues(result));
        context.setVariable("mediumPriorityIssues", getMediumPriorityIssues(result));
        context.setVariable("allIssues", result.getIssues());
        
        return templateEngine.process("report", context);
    }

    private List<Issue> getHighPriorityIssues(AnalysisResult result) {
        return result.getIssues().stream()
                .filter(issue -> issue.getSeverity() == Issue.Severity.BLOCKER || 
                                issue.getSeverity() == Issue.Severity.CRITICAL)
                .collect(Collectors.toList());
    }

    private List<Issue> getMediumPriorityIssues(AnalysisResult result) {
        return result.getIssues().stream()
                .filter(issue -> issue.getSeverity() == Issue.Severity.MAJOR)
                .collect(Collectors.toList());
    }

    private AnalysisResult.Statistics getSeverityStats(AnalysisResult result) {
        return result.getStatistics();
    }

    private AnalysisResult.Statistics getCategoryStats(AnalysisResult result) {
        return result.getStatistics();
    }

    private String extractRepoName(String url) {
        if (url == null || url.isEmpty()) {
            return "unknown-repo";
        }
        String repoName = url;
        if (repoName.endsWith(".git")) {
            repoName = repoName.substring(0, repoName.length() - 4);
        }
        int lastSlash = repoName.lastIndexOf('/');
        if (lastSlash >= 0 && lastSlash < repoName.length() - 1) {
            repoName = repoName.substring(lastSlash + 1);
        }
        return repoName;
    }
}