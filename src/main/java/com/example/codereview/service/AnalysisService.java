package com.example.codereview.service;

import com.example.codereview.entity.AnalysisResult;
import com.example.codereview.entity.RepositoryConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalysisService {

    private final CodeAnalysisService codeAnalysisService;
    private final ReportService reportService;

    private final Map<String, RepositoryConfig> repositories = new ConcurrentHashMap<>();
    private final Map<String, AnalysisResult> recentResults = new ConcurrentHashMap<>();

    public void addRepository(RepositoryConfig config) {
        repositories.put(config.getId(), config);
        log.info("Repository added: {}", config.getName());
    }

    public void removeRepository(String id) {
        repositories.remove(id);
        log.info("Repository removed: {}", id);
    }

    public List<RepositoryConfig> listRepositories() {
        return new ArrayList<>(repositories.values());
    }

    public AnalysisResult analyze(String repoId) throws Exception {
        return analyze(repoId, false);
    }

    private AnalysisResult analyze(String repoId, boolean isScheduled) throws Exception {
        RepositoryConfig config = repositories.get(repoId);
        if (config == null) {
            throw new IllegalArgumentException("Repository not found: " + repoId);
        }
        
        log.info("Starting analysis for repository: {}", config.getName());
        AnalysisResult result = codeAnalysisService.analyzeRepository(config, isScheduled);
        
        if (result.getStatus() == AnalysisResult.AnalysisStatus.COMPLETED) {
            String reportPath = reportService.saveReport(result);
            log.info("Analysis completed, report saved to: {}", reportPath);
        } else if (result.getStatus() == AnalysisResult.AnalysisStatus.SKIPPED_NO_CHANGES) {
            log.info("Analysis skipped for {}: no changes detected", config.getName());
        }
        
        recentResults.put(repoId, result);
        return result;
    }

    public AnalysisResult analyzeManual(String repoUrl, String branch) throws Exception {
        RepositoryConfig tempConfig = RepositoryConfig.builder()
                .id("manual-" + System.currentTimeMillis())
                .name(extractRepoName(repoUrl))
                .url(repoUrl)
                .branch(branch != null ? branch : "main")
                .enabled(true)
                .build();
        
        log.info("Starting manual analysis for repository: {}", repoUrl);
        AnalysisResult result = codeAnalysisService.analyzeRepository(tempConfig, false);
        
        if (result.getStatus() == AnalysisResult.AnalysisStatus.COMPLETED) {
            String reportPath = reportService.saveReport(result);
            log.info("Manual analysis completed, report saved to: {}", reportPath);
        }
        
        return result;
    }

    public void analyzeAllScheduled() {
        log.info("Starting scheduled analysis for all repositories");
        
        for (RepositoryConfig config : repositories.values()) {
            if (config.isEnabled()) {
                try {
                    analyze(config.getId(), true);
                } catch (Exception e) {
                    log.error("Scheduled analysis failed for {}", config.getName(), e);
                }
            }
        }
        
        log.info("Scheduled analysis completed");
    }

    public AnalysisResult getRecentResult(String repoId) {
        return recentResults.get(repoId);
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