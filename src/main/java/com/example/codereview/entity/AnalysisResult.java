package com.example.codereview.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisResult {
    private String id;
    private String repositoryUrl;
    private String branch;
    private String commitHash;
    private String previousCommitHash;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private long durationMs;
    private AnalysisStatus status;
    private String errorMessage;

    @Builder.Default
    private List<Issue> issues = new ArrayList<>();

    @Builder.Default
    private Statistics statistics = new Statistics();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Statistics {
        @Builder.Default
        private int totalIssues = 0;
        @Builder.Default
        private int blockerCount = 0;
        @Builder.Default
        private int criticalCount = 0;
        @Builder.Default
        private int majorCount = 0;
        @Builder.Default
        private int minorCount = 0;
        @Builder.Default
        private int infoCount = 0;
        @Builder.Default
        private int vulnerabilityCount = 0;
        @Builder.Default
        private int bugCount = 0;
        @Builder.Default
        private int codeSmellCount = 0;
        @Builder.Default
        private int securityHotspotCount = 0;
    }

    public enum AnalysisStatus {
        PENDING,
        RUNNING,
        COMPLETED,
        SKIPPED_NO_CHANGES,
        FAILED
    }
}