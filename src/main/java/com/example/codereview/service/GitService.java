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
        String repoName = extractRepoName(config.getUrl());
        Path localPath = Paths.get(System.getProperty("java.io.tmpdir"), "code-review", repoName);
        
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
    }

    private void cloneRepository(String url, String localPath, RepositoryConfig config) throws GitAPIException {
        CloneCommand cloneCommand = Git.cloneRepository()
                .setURI(url)
                .setDirectory(new File(localPath))
                .setBranch(config.getBranch() != null ? config.getBranch() : "main");

        if (config.getUsername() != null && !config.getUsername().isEmpty()) {
            CredentialsProvider credentialsProvider = 
                new UsernamePasswordCredentialsProvider(config.getUsername(), config.getPassword());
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
            
            if (config.getUsername() != null && !config.getUsername().isEmpty()) {
                CredentialsProvider credentialsProvider = 
                    new UsernamePasswordCredentialsProvider(config.getUsername(), config.getPassword());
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
}