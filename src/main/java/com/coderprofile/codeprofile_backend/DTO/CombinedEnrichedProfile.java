package com.coderprofile.codeprofile_backend.DTO;

import com.coderprofile.codeprofile_backend.models.LeetcodeRating;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
public class CombinedEnrichedProfile {
    private boolean success;
    private String message;
    private String userId;

    // GitHub Data
    private GithubRawStatsResponse githubProfile;
    private StructureSummary githubStructureSummary;

    // LeetCode Data
    private LeetcodeProfileDto leetcodeProfile;
    private LeetcodeRating leetcodeRating;  // Gemini enrichment

    // Combined AI Analysis
    private Integer overallScore;
    private String skillLevel;
    private String primarySpecialization;
    private LocalDateTime lastAnalyzedAt;

    // AI Insights
    private List<String> strengths;
    private List<String> improvementAreas;
    private List<String> recommendedTopics;
    private String detailedAnalysis;

    // Status
    private boolean githubEnriched;
    private boolean leetcodeEnriched;
    private boolean analysisComplete;

    // ✅ Constructor for success
    public CombinedEnrichedProfile(String userId, GithubRawStatsResponse githubProfile,
                                   LeetcodeProfileDto leetcodeProfile, LeetcodeRating leetcodeRating) {
        this.success = true;
        this.userId = userId;
        this.githubProfile = githubProfile;
        this.leetcodeProfile = leetcodeProfile;
        this.leetcodeRating = leetcodeRating;
        this.lastAnalyzedAt = LocalDateTime.now();
        this.strengths = List.of();
        this.improvementAreas = List.of();
        this.recommendedTopics = List.of();
    }

    // ✅ Constructor for error
    public CombinedEnrichedProfile(String message) {
        this.success = false;
        this.message = message;
        this.strengths = List.of();
        this.improvementAreas = List.of();
        this.recommendedTopics = List.of();
    }
}