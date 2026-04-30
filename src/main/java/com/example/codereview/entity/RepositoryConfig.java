package com.example.codereview.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RepositoryConfig {
    private String id;
    private String name;
    private String url;
    private String branch;
    private String localPath;
    private String username;
    private String password;
    private Boolean enabled;
    
    public Boolean getEnabled() {
        return enabled != null ? enabled : true;
    }
}