package com.example.codereview.entity;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "analysis_result")
public class AnalysisResultEntity {
    
    private static final ObjectMapper objectMapper = new ObjectMapper();
    
    @Id
    @Column(length = 64)
    private String id;
    
    @Column(name = "repository_url", nullable = false, length = 512)
    private String repositoryUrl;
    
    @Column(name = "branch", nullable = false, length = 64)
    private String branch;
    
    @Column(name = "commit_hash", length = 64)
    private String commitHash;
    
    @Column(name = "previous_commit_hash", length = 64)
    private String previousCommitHash;
    
    @Column(name = "start_time")
    private Long startTime;
    
    @Column(name = "end_time")
    private Long endTime;
    
    @Column(name = "duration_ms")
    private Long durationMs;
    
    @Column(name = "status", nullable = false, length = 32)
    private String status;
    
    @Column(name = "error_message", length = 1024)
    private String errorMessage;
    
    @Column(name = "issues_json", columnDefinition = "TEXT")
    private String issuesJson;
    
    @Column(name = "statistics_json", columnDefinition = "TEXT")
    private String statisticsJson;
    
    @Column(name = "created_at")
    private Long createdAt;
    
    public AnalysisResult toAnalysisResult() {
        List<Issue> issues = new ArrayList<>();
        AnalysisResult.Statistics statistics = new AnalysisResult.Statistics();
        
        try {
            if (this.issuesJson != null && !this.issuesJson.isEmpty()) {
                issues = objectMapper.readValue(this.issuesJson, new TypeReference<List<Issue>>() {});
            }
            if (this.statisticsJson != null && !this.statisticsJson.isEmpty()) {
                statistics = objectMapper.readValue(this.statisticsJson, AnalysisResult.Statistics.class);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to deserialize JSON", e);
        }
        
        return AnalysisResult.builder()
                .id(this.id)
                .repositoryUrl(this.repositoryUrl)
                .branch(this.branch)
                .commitHash(this.commitHash)
                .previousCommitHash(this.previousCommitHash)
                .startTime(this.startTime != null ? LocalDateTime.ofEpochSecond(this.startTime / 1000, 0, java.time.ZoneOffset.UTC) : null)
                .endTime(this.endTime != null ? LocalDateTime.ofEpochSecond(this.endTime / 1000, 0, java.time.ZoneOffset.UTC) : null)
                .durationMs(this.durationMs)
                .status(this.status != null ? AnalysisResult.AnalysisStatus.valueOf(this.status) : null)
                .errorMessage(this.errorMessage)
                .issues(issues)
                .statistics(statistics)
                .build();
    }
    
    public static AnalysisResultEntity fromAnalysisResult(AnalysisResult result) {
        String issuesJson = null;
        String statisticsJson = null;
        
        try {
            issuesJson = objectMapper.writeValueAsString(result.getIssues());
            statisticsJson = objectMapper.writeValueAsString(result.getStatistics());
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize JSON", e);
        }
        
        return AnalysisResultEntity.builder()
                .id(result.getId())
                .repositoryUrl(result.getRepositoryUrl())
                .branch(result.getBranch())
                .commitHash(result.getCommitHash())
                .previousCommitHash(result.getPreviousCommitHash())
                .startTime(result.getStartTime() != null ? result.getStartTime().toEpochSecond(java.time.ZoneOffset.UTC) * 1000 : null)
                .endTime(result.getEndTime() != null ? result.getEndTime().toEpochSecond(java.time.ZoneOffset.UTC) * 1000 : null)
                .durationMs(result.getDurationMs())
                .status(result.getStatus() != null ? result.getStatus().toString() : null)
                .errorMessage(result.getErrorMessage())
                .issuesJson(issuesJson)
                .statisticsJson(statisticsJson)
                .createdAt(System.currentTimeMillis())
                .build();
    }
}
