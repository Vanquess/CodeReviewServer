package com.example.codereview.controller;

import com.example.codereview.entity.AnalysisResult;
import com.example.codereview.entity.RepositoryConfig;
import com.example.codereview.service.AnalysisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/analysis")
@RequiredArgsConstructor
public class AnalysisController {

    private final AnalysisService analysisService;

    @PostMapping("/repositories")
    public ResponseEntity<RepositoryConfig> addRepository(@RequestBody RepositoryConfig config) {
        analysisService.addRepository(config);
        return ResponseEntity.ok(config);
    }

    @GetMapping("/repositories")
    public ResponseEntity<List<RepositoryConfig>> listRepositories() {
        return ResponseEntity.ok(analysisService.listRepositories());
    }

    @DeleteMapping("/repositories/{id}")
    public ResponseEntity<Void> removeRepository(@PathVariable String id) {
        analysisService.removeRepository(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/run/{repoId}")
    public ResponseEntity<AnalysisResult> runAnalysis(@PathVariable String repoId) {
        try {
            AnalysisResult result = analysisService.analyze(repoId);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Analysis failed for repository: {}", repoId, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping("/run/manual")
    public ResponseEntity<AnalysisResult> runManualAnalysis(
            @RequestParam String repoUrl,
            @RequestParam(required = false, defaultValue = "main") String branch) {
        try {
            AnalysisResult result = analysisService.analyzeManual(repoUrl, branch);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Manual analysis failed for repository: {}", repoUrl, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/result/{repoId}")
    public ResponseEntity<AnalysisResult> getResult(@PathVariable String repoId) {
        AnalysisResult result = analysisService.getRecentResult(repoId);
        if (result == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(result);
    }

    @PostMapping("/run/all")
    public ResponseEntity<Void> runAllAnalysis() {
        analysisService.analyzeAllScheduled();
        return ResponseEntity.accepted().build();
    }
}