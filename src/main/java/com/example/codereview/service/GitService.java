package com.example.codereview.service;

import com.example.codereview.entity.RepositoryConfig;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jgit.api.CloneCommand;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.PullCommand;
import org.eclipse.jgit.api.PullResult;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.transport.CredentialsProvider;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Slf4j
@Service
public class GitService {

    public GitOperationResult cloneOrPullRepository(RepositoryConfig config) throws Exception {
        validateRepositoryUrl(config.getUrl());
        
        String repoName = extractRepoName(config.getUrl());
        Path localPath = Paths.get(System.getProperty("java.io.tmpdir"), "code-review", repoName);
        
        try {
            GitOperationResult result;
            if (Files.exists(localPath)) {
                log.info("Repository already exists, checking for changes: {}", localPath);
                result = pullRepository(localPath.toString(), config);
            } else {
                log.info("Cloning repository to: {}", localPath);
                cloneRepository(config.getUrl(), localPath.toString(), config);
                String commitHash = getLatestCommitHash(localPath.toString());
                result = GitOperationResult.builder()
                        .localPath(localPath.toString())
                        .currentCommitHash(commitHash)
                        .isNewClone(true)
                        .hasChanges(true)
                        .build();
                log.info("Repository cloned successfully, commit: {}", commitHash);
            }
            
            return result;
        } catch (Exception e) {
            if (e instanceof org.eclipse.jgit.api.errors.TransportException && 
                (e.getMessage().contains("not authorized") || e.getMessage().contains("authentication failed"))) {
                throw new Exception(
                    "Git 认证失败，请检查：\n" +
                    "1. 如果是私有仓库，请提供正确的认证信息\n" +
                    "2. 对于 GitHub，建议使用 Personal Access Token（用户名任意，密码填 Token）\n" +
                    "3. 确保 Token 有仓库的读取权限\n" +
                    "错误详情: " + e.getMessage()
                );
            } else if (e instanceof org.eclipse.jgit.api.errors.TransportException && 
                       e.getMessage().contains("not found")) {
                throw new Exception(
                    "仓库未找到，请检查：\n" +
                    "1. 仓库地址是否正确\n" +
                    "2. 仓库是否为公开仓库\n" +
                    "3. 如果是私有仓库，请提供认证信息\n" +
                    "错误详情: " + e.getMessage()
                );
            }
            throw e;
        }
    }

    private void validateRepositoryUrl(String url) throws IllegalArgumentException {
        if (url == null || url.trim().isEmpty()) {
            throw new IllegalArgumentException("仓库地址不能为空");
        }
        
        String cleanedUrl = url.trim();
        
        // 检查是否是有效的 Git 仓库地址格式
        boolean hasValidPath = cleanedUrl.matches("^https?://[^/]+/[^/]+/[^/]+.*$");
        boolean endsWithGit = cleanedUrl.endsWith(".git");
        
        if (!hasValidPath && !endsWithGit) {
            throw new IllegalArgumentException(
                "请输入有效的仓库地址，格式应为：\n" +
                "https://github.com/用户名/仓库名\n" +
                "或\n" +
                "https://github.com/用户名/仓库名.git"
            );
        }
        
        log.info("Repository URL validation passed: {}", cleanedUrl);
    }

    private void cloneRepository(String url, String localPath, RepositoryConfig config) throws GitAPIException {
        CloneCommand cloneCommand = Git.cloneRepository()
                .setURI(url)
                .setDirectory(new File(localPath))
                .setBranch(config.getBranch() != null ? config.getBranch() : "main");

        CredentialsProvider credentialsProvider = getCredentialsProvider(config);
        if (credentialsProvider != null) {
            cloneCommand.setCredentialsProvider(credentialsProvider);
        }

        try (Git git = cloneCommand.call()) {
            log.info("Repository cloned successfully: {}", localPath);
        }
    }

    private GitOperationResult pullRepository(String localPath, RepositoryConfig config) throws GitAPIException, IOException {
        try (Git git = Git.open(new File(localPath))) {
            ObjectId oldCommitId = git.log().setMaxCount(1).call().iterator().next();
            String oldCommitHash = oldCommitId.getName();
            
            PullCommand pullCommand = git.pull();
            
            CredentialsProvider credentialsProvider = getCredentialsProvider(config);
            if (credentialsProvider != null) {
                pullCommand.setCredentialsProvider(credentialsProvider);
            }

            PullResult pullResult = pullCommand.call();
            String newCommitHash = getLatestCommitHash(localPath);
            
            boolean hasChanges = !oldCommitHash.equals(newCommitHash);
            
            if (hasChanges) {
                log.info("Repository updated, old commit: {}, new commit: {}", oldCommitHash, newCommitHash);
            } else {
                log.info("No changes detected in repository: {}", localPath);
            }
            
            return GitOperationResult.builder()
                    .localPath(localPath)
                    .currentCommitHash(newCommitHash)
                    .isNewClone(false)
                    .hasChanges(hasChanges)
                    .build();
        }
    }

    public String getLatestCommitHash(String localPath) throws GitAPIException, IOException {
        try (Git git = Git.open(new File(localPath))) {
            return git.log()
                    .setMaxCount(1)
                    .call()
                    .iterator()
                    .next()
                    .getName()
                    .toString();
        }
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

    private CredentialsProvider getCredentialsProvider(RepositoryConfig config) {
        if (config.getPassword() != null && !config.getPassword().isEmpty()) {
            String username = (config.getUsername() != null && !config.getUsername().isEmpty()) 
                ? config.getUsername() 
                : "oauth2";
            log.info("Using credentials with username: {}", username);
            return new UsernamePasswordCredentialsProvider(username, config.getPassword());
        }
        return null;
    }
}