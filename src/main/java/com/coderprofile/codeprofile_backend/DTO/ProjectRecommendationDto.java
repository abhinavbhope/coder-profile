package com.coderprofile.codeprofile_backend.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProjectRecommendationDto {

    private String projectName;
    private String projectUrl;
    private String owner;
    private String description;

    private Integer stars;
    private Integer forks;
    private Integer openIssues;
    private String primaryLanguage;
    private List<String> topics;

    // AI explanation
    private String matchReason;
    private List<String> contributionAreas;

    // AI architecture
    private String architectureAI;
    private List<String> keyComponentsAI;

    // Real GitHub structure
    private List<Map<String, Object>> rawStructure;

    // Lightweight analysis
    private String primaryArchitecture;
    private List<String> keyComponents;
    private String readmeSummary;
    private List<String> recentIssues;
    private Boolean hasContributionGuidelines;

    // Timestamps
    private LocalDateTime analyzedAt;
    private LocalDateTime lastUpdated;
}
