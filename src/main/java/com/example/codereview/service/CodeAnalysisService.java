package com.example.codereview.service;

import com.example.codereview.entity.AnalysisResult;
import com.example.codereview.entity.Issue;
import com.example.codereview.entity.RepositoryConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class CodeAnalysisService {

    private final GitService gitService;
    private final CodexService codexService;

    public AnalysisResult analyzeRepository(RepositoryConfig config) {
        return analyzeRepository(config, false);
    }

    public AnalysisResult analyzeRepository(RepositoryConfig config, boolean isScheduled) {
        String resultId = UUID.randomUUID().toString();
        AnalysisResult.AnalysisResultBuilder resultBuilder = AnalysisResult.builder()
                .id(resultId)
                .repositoryUrl(config.getUrl())
                .branch(config.getBranch() != null ? config.getBranch() : "main")
                .status(AnalysisResult.AnalysisStatus.RUNNING)
                .startTime(LocalDateTime.now());

        try {
            GitOperationResult gitResult = gitService.cloneOrPullRepository(config);
            
            resultBuilder.commitHash(gitResult.getCurrentCommitHash());
            
            if (isScheduled && !gitResult.isNewClone() && !gitResult.isHasChanges()) {
                log.info("No changes detected in repository, skipping analysis: {}", config.getUrl());
                resultBuilder.status(AnalysisResult.AnalysisStatus.SKIPPED_NO_CHANGES);
            } else {
                List<Issue> issues = analyzeCodebase(gitResult.getLocalPath());
                resultBuilder.issues(issues);
                resultBuilder.statistics(calculateStatistics(issues));
                resultBuilder.status(AnalysisResult.AnalysisStatus.COMPLETED);
                log.info("Analysis completed for {}: {} issues found", config.getUrl(), issues.size());
            }

        } catch (Exception e) {
            log.error("Analysis failed for {}", config.getUrl(), e);
            resultBuilder.status(AnalysisResult.AnalysisStatus.FAILED);
            resultBuilder.errorMessage(e.getMessage());
        }

        resultBuilder.endTime(LocalDateTime.now());
        resultBuilder.durationMs(java.time.Duration.between(
                resultBuilder.build().getStartTime(), 
                LocalDateTime.now()).toMillis());

        return resultBuilder.build();
    }

    private List<Issue> analyzeCodebase(String localPath) throws IOException {
        List<Issue> allIssues = new ArrayList<>();
        Path rootPath = Paths.get(localPath);
        
        Files.walk(rootPath)
                .filter(Files::isRegularFile)
                .filter(path -> isSupportedFile(path))
                .forEach(path -> {
                    try {
                        String content = Files.readString(path);
                        String language = detectLanguage(path);
                        List<Issue> issues = analyzeFile(content, language, path.toString());
                        allIssues.addAll(issues);
                    } catch (Exception e) {
                        log.warn("Failed to analyze file: {}", path, e);
                    }
                });
        
        return allIssues;
    }

    private boolean isSupportedFile(Path path) {
        String fileName = path.toString().toLowerCase();
        return fileName.endsWith(".java") || 
               fileName.endsWith(".py") || 
               fileName.endsWith(".js") || 
               fileName.endsWith(".ts") ||
               fileName.endsWith(".go") ||
               fileName.endsWith(".cpp") ||
               fileName.endsWith(".c");
    }

    private String detectLanguage(Path path) {
        String fileName = path.toString().toLowerCase();
        if (fileName.endsWith(".java")) return "Java";
        if (fileName.endsWith(".py")) return "Python";
        if (fileName.endsWith(".js")) return "JavaScript";
        if (fileName.endsWith(".ts")) return "TypeScript";
        if (fileName.endsWith(".go")) return "Go";
        if (fileName.endsWith(".cpp") || fileName.endsWith(".c")) return "C++";
        return "Unknown";
    }

    private List<Issue> analyzeFile(String content, String language, String filePath) {
        List<Issue> issues = new ArrayList<>();
        
        try {
            String codexResponse = codexService.analyzeCode(content, language);
            issues.addAll(parseCodexResponse(codexResponse, filePath));
        } catch (Exception e) {
            log.warn("Codex analysis failed for {}, using local analysis", filePath);
            issues.addAll(localAnalysis(content, filePath));
        }
        
        return issues;
    }

    private List<Issue> parseCodexResponse(String response, String filePath) {
        List<Issue> issues = new ArrayList<>();
        
        try {
            Pattern issuePattern = Pattern.compile(
                "(漏洞|缺陷|代码异味|安全热点)\\s*[：:]\\s*(.+?)\\s*" +
                "严重程度\\s*[：:]\\s*(BLOCKER|CRITICAL|MAJOR|MINOR|INFO)\\s*" +
                "问题描述\\s*[：:]\\s*(.+?)\\s*" +
                "(代码位置|行号)\\s*[：:]\\s*(\\d+)\\s*" +
                "修复建议\\s*[：:]\\s*(.+?)(?=\\n\\d+\\.|\\z)",
                Pattern.DOTALL
            );
            
            Matcher matcher = issuePattern.matcher(response);
            while (matcher.find()) {
                Issue.IssueBuilder issueBuilder = Issue.builder()
                        .id(UUID.randomUUID().toString())
                        .category(mapCategory(matcher.group(1)).name())
                        .title(matcher.group(2))
                        .severity(Issue.Severity.valueOf(matcher.group(3)))
                        .description(matcher.group(4))
                        .lineNumber(Integer.parseInt(matcher.group(6)))
                        .filePath(filePath)
                        .suggestion(matcher.group(7));
                
                issues.add(issueBuilder.build());
            }
        } catch (Exception e) {
            log.warn("Failed to parse Codex response, falling back to local analysis");
        }
        
        return issues;
    }

    private Issue.Category mapCategory(String category) {
        return switch (category) {
            case "漏洞" -> Issue.Category.VULNERABILITY;
            case "缺陷" -> Issue.Category.BUG;
            case "代码异味" -> Issue.Category.CODE_SMELL;
            case "安全热点" -> Issue.Category.SECURITY_HOTSPOT;
            default -> Issue.Category.CODE_SMELL;
        };
    }

    private List<Issue> localAnalysis(String content, String filePath) {
        List<Issue> issues = new ArrayList<>();
        
        String[] lines = content.split("\n");
        
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            int lineNumber = i + 1;
            
            if (line.contains("System.out.println") || line.contains("console.log")) {
                issues.add(createIssue(
                    "调试代码残留",
                    "生产代码中不应包含调试输出语句",
                    Issue.Severity.MINOR,
                    Issue.Category.CODE_SMELL,
                    filePath,
                    lineNumber,
                    line,
                    "移除调试输出语句或使用日志框架替代"
                ));
            }
            
            if (line.contains("TODO") || line.contains("FIXME")) {
                issues.add(createIssue(
                    "未完成的代码标记",
                    "代码中存在未完成的任务标记",
                    Issue.Severity.MINOR,
                    Issue.Category.CODE_SMELL,
                    filePath,
                    lineNumber,
                    line,
                    "完成标记的任务或移除标记"
                ));
            }
            
            if (line.matches(".*password.*=.*['\"].*['\"].*") || 
                line.matches(".*secret.*=.*['\"].*['\"].*")) {
                issues.add(createIssue(
                    "硬编码敏感信息",
                    "检测到可能的硬编码密码或密钥",
                    Issue.Severity.CRITICAL,
                    Issue.Category.VULNERABILITY,
                    filePath,
                    lineNumber,
                    line,
                    "使用环境变量或配置文件管理敏感信息"
                ));
            }
            
            if (line.contains("catch") && line.contains("Exception") && line.contains("{}")) {
                issues.add(createIssue(
                    "空异常处理",
                    "捕获异常但未进行任何处理",
                    Issue.Severity.MAJOR,
                    Issue.Category.BUG,
                    filePath,
                    lineNumber,
                    line,
                    "添加异常处理逻辑或重新抛出异常"
                ));
            }
            
            if (line.length() > 120) {
                issues.add(createIssue(
                    "代码行过长",
                    "代码行超过120字符限制",
                    Issue.Severity.MINOR,
                    Issue.Category.CODE_SMELL,
                    filePath,
                    lineNumber,
                    line,
                    "拆分过长的代码行以提高可读性"
                ));
            }
        }
        
        return issues;
    }

    private Issue createIssue(String title, String description, Issue.Severity severity,
                              Issue.Category category, String filePath, int lineNumber,
                              String codeSnippet, String suggestion) {
        return Issue.builder()
                .id(UUID.randomUUID().toString())
                .title(title)
                .description(description)
                .severity(severity)
                .category(category.name())
                .filePath(filePath)
                .lineNumber(lineNumber)
                .codeSnippet(codeSnippet)
                .suggestion(suggestion)
                .build();
    }

    private AnalysisResult.Statistics calculateStatistics(List<Issue> issues) {
        AnalysisResult.Statistics.StatisticsBuilder stats = AnalysisResult.Statistics.builder();
        
        for (Issue issue : issues) {
            stats.totalIssues(stats.build().getTotalIssues() + 1);
            
            switch (issue.getSeverity()) {
                case BLOCKER -> stats.blockerCount(stats.build().getBlockerCount() + 1);
                case CRITICAL -> stats.criticalCount(stats.build().getCriticalCount() + 1);
                case MAJOR -> stats.majorCount(stats.build().getMajorCount() + 1);
                case MINOR -> stats.minorCount(stats.build().getMinorCount() + 1);
                case INFO -> stats.infoCount(stats.build().getInfoCount() + 1);
            }
            
            switch (issue.getCategory()) {
                case "VULNERABILITY" -> stats.vulnerabilityCount(stats.build().getVulnerabilityCount() + 1);
                case "BUG" -> stats.bugCount(stats.build().getBugCount() + 1);
                case "CODE_SMELL" -> stats.codeSmellCount(stats.build().getCodeSmellCount() + 1);
                case "SECURITY_HOTSPOT" -> stats.securityHotspotCount(stats.build().getSecurityHotspotCount() + 1);
            }
        }
        
        return stats.build();
    }
}
