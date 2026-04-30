package com.example.codereview.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "repository_config")
public class RepositoryConfigEntity {
    
    @Id
    @Column(length = 64)
    private String id;
    
    @Column(nullable = false, length = 128)
    private String name;
    
    @Column(nullable = false, length = 512)
    private String url;
    
    @Column(nullable = false, length = 64)
    private String branch;
    
    @Column(length = 256)
    private String localPath;
    
    @Column(length = 128)
    private String username;
    
    @Column(length = 256)
    private String password;
    
    @Column(nullable = false)
    private Boolean enabled;
    
    @Column(name = "created_at")
    private Long createdAt;
    
    @Column(name = "updated_at")
    private Long updatedAt;

    public RepositoryConfig toRepositoryConfig() {
        return RepositoryConfig.builder()
                .id(this.id)
                .name(this.name)
                .url(this.url)
                .branch(this.branch)
                .localPath(this.localPath)
                .username(this.username)
                .password(this.password)
                .enabled(this.enabled)
                .build();
    }

    public static RepositoryConfigEntity fromRepositoryConfig(RepositoryConfig config) {
        long now = System.currentTimeMillis();
        return RepositoryConfigEntity.builder()
                .id(config.getId())
                .name(config.getName())
                .url(config.getUrl())
                .branch(config.getBranch())
                .localPath(config.getLocalPath())
                .username(config.getUsername())
                .password(config.getPassword())
                .enabled(config.getEnabled())
                .createdAt(now)
                .updatedAt(now)
                .build();
    }
}
