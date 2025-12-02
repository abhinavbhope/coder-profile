package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
public class RepoDto {
    private String repoName;
    private String primaryLanguage;
    private Integer starCount;
    private Integer forkCount;
    private Integer commitCount30d;
    private Integer totalCommits;
    private Boolean hasReadme;
    private Boolean hasTests;
    private Boolean hasDockerfile;
    private Boolean hasCi;
    private Long repoSizeKb;
    private String topics;

    // 🆕 Structure analysis fields
    private com.coderprofile.codeprofile_backend.models.RepositoryStructure repositoryStructure;
    private Double architectureScore;
    private Double codeOrganizationScore;
    private Double testingSetupScore;
    private List<String> detectedPatterns;

    // 🆕 ADD: AI Enrichment fields (missing from your current DTO)
    private Integer qualityScore;       // 0-100 from Gemini
    private String qualityReason;      // short English sentence from Gemini
}