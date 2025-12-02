package com.coderprofile.codeprofile_backend.models;

import com.coderprofile.codeprofile_backend.models.RepositoryStructure;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
public class ProjectAnalysis {
    // Basic project stats
    private String primaryLanguage;
    private List<String> languages;
    private List<String> topics;
    private Integer stars;
    private Integer forks;
    private Integer openIssues;

    // Project structure (from your existing GitHubStructureService)
    private RepositoryStructure repositoryStructure;

    // Project metadata
    private String readmeSummary;
    private List<String> recentIssues;
    private Boolean hasContributionGuidelines;
    private LocalDateTime lastCommit;

    // Analysis metadata
    private LocalDateTime analyzedAt;
}