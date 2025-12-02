// LeetCodeAnalyticsDTO.java
package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class LeetCodeAnalyticsDTO {
    private ProblemSolvingDTO problemSolving;
    private ContestPerformanceDTO contestPerformance;
    private TopicAnalysisDTO topicAnalysis;
    private ActivityPatternDTO activityPattern;

    // ✅ Make all nested classes STATIC
    @Data
    public static class ProblemSolvingDTO {
        private DifficultyBreakdownDTO difficultyBreakdown;
        private AcceptanceStatsDTO acceptanceStats;
        private List<ProblemTrendDTO> monthlyTrend;
    }

    @Data
    public static class DifficultyBreakdownDTO {
        private Integer easySolved;
        private Integer mediumSolved;
        private Integer hardSolved;
        private Integer totalSolved;
        private Map<String, Double> difficultyPercentages;
    }

    @Data
    public static class AcceptanceStatsDTO {
        private Integer totalSubmissions;
        private Integer acceptedSubmissions;
        private Double acceptanceRate;
        private Map<String, Double> beatPercentages;
    }

    @Data
    public static class ProblemTrendDTO {
        private String month;
        private Integer problemsSolved;
        private Integer easySolved;
        private Integer mediumSolved;
        private Integer hardSolved;
    }

    @Data
    public static class ContestPerformanceDTO {
        private Double currentRating;
        private Integer attendedContests;
        private Integer globalRanking;
        private Double topPercentage;
        private List<ContestHistoryDTO> contestHistory;
    }

    @Data
    public static class ContestHistoryDTO {
        private String contestName;
        private Double rating;
        private Integer ranking;
        private String date;
    }

    @Data
    public static class TopicAnalysisDTO {
        private List<TopicPerformanceDTO> topTopics;
        private List<TopicPerformanceDTO> weakTopics;
        private Map<String, Integer> topicSolvedCounts;
    }

    @Data
    public static class TopicPerformanceDTO {
        private String topicName;
        private Integer solvedCount;
        private Double proficiency;
        private String trend;
    }

    @Data
    public static class ActivityPatternDTO {
        private Map<String, Integer> submissionCalendar;
        private Integer currentStreak;
        private Integer longestStreak;
        private Integer totalActiveDays;
        private List<DailyActivityDTO> weeklyActivity;
    }

    @Data
    public static class DailyActivityDTO {
        private String day;
        private Integer submissionCount;
        private Integer problemCount;
    }
}