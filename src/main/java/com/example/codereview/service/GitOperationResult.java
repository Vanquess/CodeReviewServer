package com.example.codereview.service;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GitOperationResult {
    private String localPath;
    private String currentCommitHash;
    private boolean isNewClone;
    private boolean hasChanges;
}
