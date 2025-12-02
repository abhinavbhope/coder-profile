// GitHubAnalyticsDTO.java
package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class GitHubAnalyticsDTO {
    private LanguageAnalysisDTO languageAnalysis;
    private RepositoryQualityDTO repositoryQuality;
    private ActivityMetricsDTO activityMetrics;
    private FeatureAdoptionDTO featureAdoption;

    // ✅ Make all nested classes STATIC
    @Data
    public static class LanguageAnalysisDTO {
        private List<LanguageDistributionDTO> distribution;
        private String primaryLanguage;
        private Double primaryLanguagePct;
    }

    @Data
    public static class LanguageDistributionDTO {
        private String language;
        private Double percentage;
        private Long bytes;
        private Integer repoCount;
    }

    @Data
    public static class RepositoryQualityDTO {
        private Double averageQualityScore;
        private List<RepoScoreDTO> topRepositories;
        private QualityTrendDTO trend;
    }

    @Data
    public static class RepoScoreDTO {
        private String repoName;
        private Integer qualityScore;
        private String qualityReason;
        private String primaryLanguage;
        private Integer stars;
    }

    @Data
    public static class QualityTrendDTO {
        private Double weeklyChange;
        private String trendDirection;
    }

    @Data
    public static class ActivityMetricsDTO {
        private List<CommitActivityDTO> last30DaysCommits;
        private Integer totalCommits30d;
        private Integer weeklyAverage;
    }

    @Data
    public static class CommitActivityDTO {
        private String date;
        private Integer commitCount;
    }

    @Data
    public static class FeatureAdoptionDTO {
        private Integer reposWithReadme;
        private Integer reposWithTests;
        private Integer reposWithDocker;
        private Integer reposWithCI;
        private Double readmeCoverage;
        private Double testCoverage;
    }
}