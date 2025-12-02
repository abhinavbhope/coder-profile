package com.coderprofile.codeprofile_backend.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
public class EnrichedProfileResponse {
    /* ---------- GitHub ---------- */
    private String githubUsername;
    private Integer derivedScore;
    private String derivedLevel;
    private List<RepoQuality> repoQualities;

    /* ---------- LeetCode ---------- */
    private String leetcodeUsername;
    private Double overallScore;
    private Double problemSolvingScore;
    private Double algorithmScore;
    private Double dataStructureScore;
    private Double contestPerformanceScore;
    private String skillLevel;
    private String primarySpecialization;
    private List<String> strengths;
    private List<String> improvementAreas;
    private List<String> recommendedTopics;
    private String detailedAnalysis;

    /* ---------- inner ---------- */
    @Data
    @AllArgsConstructor
    public static class RepoQuality {
        private String repoName;
        private Integer qualityScore;
        private String qualityReason;
    }
}
