package com.coderprofile.codeprofile_backend.DTO;

import com.coderprofile.codeprofile_backend.models.RepositoryStructure;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
public class InDepthEnrichedProfileResponse {
    // Add success and message fields for error handling
    private boolean success = true;
    private String message;

    private String userId;
    private String email;
    private String fullName;

    // Platform connections status
    private PlatformStatus platformStatus;

    // GitHub In-Depth Analysis
    private GithubInDepthAnalysis githubAnalysis;

    // LeetCode In-Depth Analysis
    private LeetcodeInDepthAnalysis leetcodeAnalysis;

    // Cross-Platform Skill Assessment
    private SkillAssessmentDTO skillAssessment;

    // Combined AI Insights
    private CombinedInsights combinedInsights;

    // Analysis Metadata
    private AnalysisMetadata metadata;

    @Data
    @NoArgsConstructor
    public static class PlatformStatus {
        private boolean githubConnected;
        private String githubUsername;
        private LocalDateTime githubLastSynced;
        private boolean githubEnriched;

        private boolean leetcodeConnected;
        private String leetcodeUsername;
        private LocalDateTime leetcodeLastSynced;
        private boolean leetcodeEnriched;
    }

    @Data
    @NoArgsConstructor
    public static class GithubInDepthAnalysis {
        // Core Metrics
        private GithubProfileDto profileSummary;

        // Detailed Analytics
        private GitHubAnalyticsDTO analytics;

        // Structure Analysis
        private List<RepoStructureAnalysis> repoStructures;

        // AI Enrichment
        private Integer derivedScore;
        private String derivedLevel;
        private String githubAnalysisReasoning;
        private LocalDateTime scoreCalculatedAt;
    }

    @Data
    @NoArgsConstructor
    public static class LeetcodeInDepthAnalysis {
        // Core Profile
        private LeetcodeProfileDto profileSummary;

        // Detailed Analytics
        private LeetCodeAnalyticsDTO analytics;

        // AI Enrichment
        private LeetcodeRatingDto geminiRating;

        // Contest Performance
        private List<ContestPerformance> contestHistory;
    }

    @Data
    @NoArgsConstructor
    public static class RepoStructureAnalysis {
        private String repoName;
        private RepositoryStructure repositoryStructure;
        private Double architectureScore;
        private Double codeOrganizationScore;
        private Double testingSetupScore;
        private List<String> detectedPatterns;
        private String qualityReason;
        private Integer qualityScore;
    }

    @Data
    @NoArgsConstructor
    public static class CombinedInsights {
        private OverallAssessment overallAssessment;
        private TechnicalProficiency technicalProficiency;
        private CareerRecommendations careerRecommendations;
    }

    @Data
    @NoArgsConstructor
    public static class OverallAssessment {
        private Double combinedScore;
        private String skillLevel;
        private String primarySpecialization;
        private String detailedAnalysis;
        private List<String> keyStrengths;
        private List<String> growthAreas;
    }

    @Data
    @NoArgsConstructor
    public static class TechnicalProficiency {
        private Map<String, Double> languageProficiency;
        private Map<String, Double> frameworkProficiency;
        private Map<String, Double> architecturePatterns;
        private Map<String, Double> problemSolvingSkills;
    }

    @Data
    @NoArgsConstructor
    public static class CareerRecommendations {
        private List<String> immediateActions;
        private List<String> longTermGoals;
        private List<LearningPath> learningPaths;
        private List<String> recommendedTechnologies;
    }

    @Data
    @NoArgsConstructor
    public static class LearningPath {
        private String topic;
        private String priority;
        private String timeline;
        private List<String> resources;
        private String targetOutcome;
    }

    @Data
    @NoArgsConstructor
    public static class ContestPerformance {
        private String contestName;
        private Double rating;
        private Integer rank;
        private Integer problemsSolved;
        private Long contestTime;
        private String performanceLevel;
    }

    @Data
    @NoArgsConstructor
    public static class AnalysisMetadata {
        private LocalDateTime generatedAt;
        private LocalDateTime githubLastAnalyzed;
        private LocalDateTime leetcodeLastAnalyzed;
        private String dataFreshness;
        private boolean hasCompleteData;
        private List<String> dataSources;
        private String analysisVersion;
    }
}