package com.coderprofile.codeprofile_backend.models;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
public class LightweightProjectAnalysis {

    private String primaryLanguage;
    private Integer stars;
    private Integer forks;
    private Integer openIssues;
    private List<String> topics;

    // Raw structure from GitHub (root-only, minimal)
    private List<Map<String, Object>> rawStructure;

    // Backend structure analysis
    private String primaryArchitecture;
    private List<String> keyComponents;

    // Description
    private String readmeSummary;

    // Issues
    private List<String> recentIssues;
    private Boolean hasContributionGuidelines;

    // Timestamps
    private LocalDateTime analyzedAt;
    private LocalDateTime lastCommit;
}
