package com.example.codereview.service;

import com.example.codereview.entity.*;
import com.example.codereview.repository.AnalysisResultRepository;
import com.example.codereview.repository.RepositoryConfigRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalysisService {

    private final CodeAnalysisService codeAnalysisService;
    private final ReportService reportService;
    private final RepositoryConfigRepository repositoryConfigRepository;
    private final AnalysisResultRepository analysisResultRepository;

    private final Map<String, RepositoryConfig> repositories = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        loadRepositoriesFromDatabase();
        log.info("Loaded {} repositories from database", repositories.size());
    }

    private void loadRepositoriesFromDatabase() {
        List<RepositoryConfigEntity> entities = repositoryConfigRepository.findAll();
        for (RepositoryConfigEntity entity : entities) {
            repositories.put(entity.getId(), entity.toRepositoryConfig());
        }
    }

    @Transactional
    public void addRepository(RepositoryConfig config) {
        RepositoryConfigEntity entity = RepositoryConfigEntity.fromRepositoryConfig(config);
        repositoryConfigRepository.save(entity);
        repositories.put(config.getId(), config);
        log.info("Repository added: {}", config.getName());
    }

    @Transactional
    public void updateRepository(RepositoryConfig config) {
        RepositoryConfigEntity entity = RepositoryConfigEntity.fromRepositoryConfig(config);
        repositoryConfigRepository.save(entity);
        repositories.put(config.getId(), config);
        log.info("Repository updated: {}", config.getName());
    }

    public RepositoryConfig getRepository(String id) {
        return repositories.get(id);
    }

    @Transactional
    public void removeRepository(String id) {
        repositoryConfigRepository.deleteById(id);
        repositories.remove(id);
        log.info("Repository removed: {}", id);
    }

    public List<RepositoryConfig> listRepositories() {
        return repositories.values().stream().collect(Collectors.toList());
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
        
        saveAnalysisResult(result);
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
        
        saveAnalysisResult(result);
        return result;
    }

    public void analyzeAllScheduled() {
        log.info("Starting scheduled analysis for all repositories");
        
        for (RepositoryConfig config : repositories.values()) {
            if (config.getEnabled()) {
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
        RepositoryConfig config = repositories.get(repoId);
        if (config == null) {
            return null;
        }
        
        Optional<AnalysisResultEntity> entityOpt = analysisResultRepository
                .findFirstByRepositoryUrlOrderByCreatedAtDesc(config.getUrl());
        
        return entityOpt.map(AnalysisResultEntity::toAnalysisResult).orElse(null);
    }

    public List<AnalysisResult> getRecentAnalyses(int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        List<AnalysisResultEntity> entities = analysisResultRepository.findAllByOrderByCreatedAtDesc(pageable);
        return entities.stream()
                .map(AnalysisResultEntity::toAnalysisResult)
                .collect(Collectors.toList());
    }

    @Transactional
    protected void saveAnalysisResult(AnalysisResult result) {
        AnalysisResultEntity entity = AnalysisResultEntity.fromAnalysisResult(result);
        analysisResultRepository.save(entity);
        log.info("Analysis result saved to database: {}", result.getId());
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
