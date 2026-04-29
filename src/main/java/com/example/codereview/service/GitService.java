package com.example.codereview.service;

import com.example.codereview.entity.RepositoryConfig;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jgit.api.CloneCommand;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.PullCommand;
import org.eclipse.jgit.api.errors.GitAPIException;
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

    public String cloneOrPullRepository(RepositoryConfig config) throws Exception {
        String repoName = extractRepoName(config.getUrl());
        Path localPath = Paths.get(System.getProperty("java.io.tmpdir"), "code-review", repoName);
        
        if (Files.exists(localPath)) {
            log.info("Repository already exists, pulling latest changes: {}", localPath);
            pullRepository(localPath.toString(), config);
        } else {
            log.info("Cloning repository to: {}", localPath);
            cloneRepository(config.getUrl(), localPath.toString(), config);
        }
        
        return localPath.toString();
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

    private void pullRepository(String localPath, RepositoryConfig config) throws GitAPIException, IOException {
        try (Git git = Git.open(new File(localPath))) {
            PullCommand pullCommand = git.pull();
            
            if (config.getUsername() != null && !config.getUsername().isEmpty()) {
                CredentialsProvider credentialsProvider = 
                    new UsernamePasswordCredentialsProvider(config.getUsername(), config.getPassword());
                pullCommand.setCredentialsProvider(credentialsProvider);
            }

            pullCommand.call();
            log.info("Repository pulled successfully: {}", localPath);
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