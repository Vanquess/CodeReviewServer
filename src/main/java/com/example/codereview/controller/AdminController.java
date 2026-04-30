package com.example.codereview.controller;

import com.example.codereview.config.AiConfig;
import com.example.codereview.entity.AnalysisResult;
import com.example.codereview.entity.RepositoryConfig;
import com.example.codereview.service.AiService;
import com.example.codereview.service.AnalysisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Controller
@RequiredArgsConstructor
public class AdminController {

    private final AnalysisService analysisService;
    private final AiConfig aiConfig;
    private final AiService aiService;

    @GetMapping("/")
    public String index(Model model) {
        List<RepositoryConfig> repositories = analysisService.listRepositories();
        List<AnalysisResult> recentAnalyses = analysisService.getRecentAnalyses(10);
        model.addAttribute("repositories", repositories);
        model.addAttribute("recentAnalyses", recentAnalyses);
        return "index";
    }

    @GetMapping("/admin")
    public String admin(Model model) {
        List<RepositoryConfig> repositories = analysisService.listRepositories();
        List<AnalysisResult> recentAnalyses = analysisService.getRecentAnalyses(20);
        
        Map<String, AnalysisResult> latestResults = new HashMap<>();
        for (RepositoryConfig repo : repositories) {
            AnalysisResult result = analysisService.getRecentResult(repo.getId());
            if (result != null) {
                latestResults.put(repo.getId(), result);
            }
        }
        
        model.addAttribute("repositories", repositories);
        model.addAttribute("recentAnalyses", recentAnalyses);
        model.addAttribute("latestResults", latestResults);
        model.addAttribute("aiConfig", aiConfig);
        return "admin";
    }

    @GetMapping("/admin/repository/{id}/edit")
    public String editRepositoryForm(@PathVariable String id, Model model, RedirectAttributes redirectAttributes) {
        RepositoryConfig config = analysisService.getRepository(id);
        if (config == null) {
            redirectAttributes.addFlashAttribute("error", "仓库不存在：" + id);
            return "redirect:/admin";
        }
        model.addAttribute("repo", config);
        return "edit-repo";
    }

    @PostMapping("/admin/repository/add")
    public String addRepository(
            @RequestParam String name,
            @RequestParam String url,
            @RequestParam(defaultValue = "main") String branch,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String password,
            RedirectAttributes redirectAttributes) {

        try {
            RepositoryConfig config = RepositoryConfig.builder()
                    .id(String.valueOf(System.currentTimeMillis()))
                    .name(name)
                    .url(url)
                    .branch(branch)
                    .username(username)
                    .password(password)
                    .enabled(true)
                    .build();

            analysisService.addRepository(config);
            redirectAttributes.addFlashAttribute("success", "仓库添加成功！");
        } catch (Exception e) {
            log.error("Failed to add repository", e);
            redirectAttributes.addFlashAttribute("error", "添加仓库失败：" + e.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/admin/repository/{id}/edit")
    public String editRepository(
            @PathVariable String id,
            @RequestParam String name,
            @RequestParam String url,
            @RequestParam String branch,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String password,
            @RequestParam(defaultValue = "false") Boolean enabled,
            RedirectAttributes redirectAttributes) {

        try {
            RepositoryConfig existingConfig = analysisService.getRepository(id);
            if (existingConfig == null) {
                redirectAttributes.addFlashAttribute("error", "仓库不存在：" + id);
                return "redirect:/admin";
            }

            RepositoryConfig config = RepositoryConfig.builder()
                    .id(id)
                    .name(name)
                    .url(url)
                    .branch(branch)
                    .username(username)
                    .password(password)
                    .enabled(enabled)
                    .build();

            analysisService.updateRepository(config);
            redirectAttributes.addFlashAttribute("success", "仓库更新成功！");
        } catch (Exception e) {
            log.error("Failed to update repository", e);
            redirectAttributes.addFlashAttribute("error", "更新仓库失败：" + e.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/admin/repository/{id}/delete")
    public String deleteRepository(@PathVariable String id, RedirectAttributes redirectAttributes) {
        try {
            analysisService.removeRepository(id);
            redirectAttributes.addFlashAttribute("success", "仓库删除成功！");
        } catch (Exception e) {
            log.error("Failed to delete repository", e);
            redirectAttributes.addFlashAttribute("error", "删除仓库失败：" + e.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/admin/analysis/{repoId}/run")
    public String runAnalysis(@PathVariable String repoId, RedirectAttributes redirectAttributes) {
        try {
            AnalysisResult result = analysisService.analyze(repoId);
            if (result.getStatus() == AnalysisResult.AnalysisStatus.COMPLETED) {
                redirectAttributes.addFlashAttribute("success", 
                    "分析完成！发现 " + result.getStatistics().getTotalIssues() + " 个问题。");
            } else if (result.getStatus() == AnalysisResult.AnalysisStatus.SKIPPED_NO_CHANGES) {
                redirectAttributes.addFlashAttribute("info", "分析已跳过：代码无更新。");
            }
        } catch (Exception e) {
            log.error("Analysis failed", e);
            redirectAttributes.addFlashAttribute("error", "分析失败：" + e.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/admin/analysis/all")
    public String runAllAnalysis(RedirectAttributes redirectAttributes) {
        try {
            analysisService.analyzeAllScheduled();
            redirectAttributes.addFlashAttribute("success", "已开始对所有仓库进行分析！");
        } catch (Exception e) {
            log.error("Failed to run all analysis", e);
            redirectAttributes.addFlashAttribute("error", "批量分析失败：" + e.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/admin/analysis/manual")
    public String runManualAnalysis(
            @RequestParam String repoUrl,
            @RequestParam(defaultValue = "main") String branch,
            RedirectAttributes redirectAttributes) {
        try {
            AnalysisResult result = analysisService.analyzeManual(repoUrl, branch);
            if (result.getStatus() == AnalysisResult.AnalysisStatus.COMPLETED) {
                redirectAttributes.addFlashAttribute("success", 
                    "手动分析完成！发现 " + result.getStatistics().getTotalIssues() + " 个问题。");
            }
        } catch (Exception e) {
            log.error("Manual analysis failed", e);
            redirectAttributes.addFlashAttribute("error", "手动分析失败：" + e.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/admin/test-ai")
    public String testAiConnection(RedirectAttributes redirectAttributes) {
        try {
            String result = aiService.testConnection();
            redirectAttributes.addFlashAttribute("success", result);
        } catch (Exception e) {
            log.error("AI connection test failed", e);
            redirectAttributes.addFlashAttribute("error", "测试失败: " + e.getMessage());
        }
        return "redirect:/admin";
    }
}
