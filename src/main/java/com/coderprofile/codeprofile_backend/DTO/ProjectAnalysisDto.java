package com.coderprofile.codeprofile_backend.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProjectAnalysisDto {
    // Basic project stats
    private String primaryLanguage;
    private List<String> languages;
    private List<String> topics;
    private Integer stars;
    private Integer forks;
    private Integer openIssues;

    // Structure summary (simplified for frontend)
    private String architecture;
    private Double structureQuality;
    private Boolean hasContributionGuidelines;
    private String readmeSummary;

    // Activity indicators
    private LocalDateTime lastCommit;
    private Integer recentActivityScore; // 0-100 based on recent commits/issues
}