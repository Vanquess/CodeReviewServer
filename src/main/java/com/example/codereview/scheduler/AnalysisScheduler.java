package com.example.codereview.scheduler;

import com.example.codereview.service.AnalysisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AnalysisScheduler {

    private final AnalysisService analysisService;

    @Value("${code-review.schedule.enabled:true}")
    private boolean scheduleEnabled;

    @Scheduled(cron = "${code-review.schedule.cron:0 0 2 * * ?}")
    public void scheduledAnalysis() {
        if (!scheduleEnabled) {
            log.info("Scheduled analysis is disabled");
            return;
        }
        
        log.info("Starting scheduled code analysis");
        analysisService.analyzeAllScheduled();
        log.info("Scheduled code analysis completed");
    }
}