// DashboardOverviewDTO.java
package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class DashboardOverviewDTO {
    private OverallScoreDTO overallScores;
    private PlatformStatsDTO platformStats;
    private ActivitySummaryDTO activitySummary;
    private List<QuickStatDTO> quickStats;

    // ✅ Make all nested classes STATIC
    @Data
    public static class OverallScoreDTO {
        private Integer totalScore;
        private String skillLevel;
        private String primarySpecialization;
        private Integer globalRanking;
    }

    @Data
    public static class PlatformStatsDTO {
        private GitHubStatsDTO github;
        private LeetCodeStatsDTO leetcode;
    }

    @Data
    public static class GitHubStatsDTO {
        private Integer publicRepos;
        private Integer totalStars;
        private Integer followers;
        private Integer lastYearCommits;
        private String primaryLanguage;
    }

    @Data
    public static class LeetCodeStatsDTO {
        private Integer totalSolved;
        private Integer ranking;
        private Double contestRating;
        private Integer currentStreak;
    }

    @Data
    public static class ActivitySummaryDTO {
        private Integer totalActiveDays;
        private Integer currentStreak;
        private Map<String, Integer> recentActivity;
    }

    @Data
    public static class QuickStatDTO {
        private String title;
        private String value;
        private String icon;
        private String trend;
    }
}