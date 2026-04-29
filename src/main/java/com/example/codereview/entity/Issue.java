package com.example.codereview.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Issue {
    private String id;
    private String title;
    private String description;
    private Severity severity;
    private String category;
    private String filePath;
    private Integer lineNumber;
    private String codeSnippet;
    private String suggestion;

    public enum Severity {
        BLOCKER,
        CRITICAL,
        MAJOR,
        MINOR,
        INFO
    }

    public enum Category {
        BUG,
        VULNERABILITY,
        CODE_SMELL,
        SECURITY_HOTSPOT
    }
}