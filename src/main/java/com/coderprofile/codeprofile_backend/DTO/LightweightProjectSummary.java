package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class LightweightProjectSummary {
    private String primaryLanguage;
    private Integer stars;
    private Integer forks;
    private Integer openIssues;
    private List<String> topics;

    // From lightweight GitHubStructureService (later)
    private String architecture;
    private Double structureQualityScore;
    private List<String> keyFiles;  // max 20–40 files
    private List<String> keyDirectories; // top-level dirs like /src /app

    private String readmeSummary;
    private List<String> recentIssues;
    private Boolean hasContributionGuidelines;

    private LocalDateTime lastCommit;
    private LocalDateTime analyzedAt;
}
