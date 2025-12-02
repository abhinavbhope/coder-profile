package com.coderprofile.codeprofile_backend.models;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
public class ProjectRecommendation {

    // Basic project data
    private String projectName;
    private String projectUrl;
    private String owner;
    private String description;

    private Integer stars;
    private Integer forks;
    private Integer openIssues;
    private String primaryLanguage;
    private List<String> topics;

    // AI match metadata
    private String matchReason;
    private List<String> contributionAreas;

    // Lightweight structure analysis (backend)
    private String primaryArchitecture;
    private List<String> keyComponents;

    // AI-enhanced structure detection (from OpenRouter AI)
    private String architectureAI;
    private List<String> keyComponentsAI;

    // Include raw structure for UI tree view
    private List<Map<String, Object>> rawStructure;

    // Readme & issues
    private String readmeSummary;
    private List<String> recentIssues;
    private Boolean hasContributionGuidelines;

    // Timestamps
    private LocalDateTime analyzedAt;
    private LocalDateTime lastUpdated;
}
