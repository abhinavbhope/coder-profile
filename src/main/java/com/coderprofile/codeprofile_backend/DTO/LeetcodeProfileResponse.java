package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
public class LeetcodeProfileResponse {
    private String leetcodeUsername;
    private Integer ranking;
    private Integer reputation;
    private ProblemStatsResponse problemStats;
    private List<BeatStatsResponse> beatStats;
    private ContestSummaryResponse contestSummary;
    private List<ProblemTopicResponse> allTopics;
    private ActivityDataResponse activityData;

    @Data
    @NoArgsConstructor
    public static class ProblemStatsResponse {
        private Integer totalSolved;
        private Integer easySolved;
        private Integer mediumSolved;
        private Integer hardSolved;
        private Integer totalSubmissions;
        private Integer acceptedSubmissions;
    }

    @Data
    @NoArgsConstructor
    public static class BeatStatsResponse {
        private String difficulty; // Easy / Medium / Hard
        private Double percentage; // percentile
    }

    @Data
    @NoArgsConstructor
    public static class ContestSummaryResponse {
        private Integer attendedContestsCount;
        private Double rating;
        private Integer globalRanking;
        private Integer totalParticipants;
        private Double topPercentage;
    }

    @Data
    @NoArgsConstructor
    public static class ProblemTopicResponse {
        private String topicName;
        private String topicSlug;
        private Integer solvedCount;
    }

    @Data
    @NoArgsConstructor
    public static class ActivityDataResponse {
        private List<Integer> activeYears;
        private Integer streak;
        private Integer totalActiveDays;
        private Map<String, Integer> submissionCalendar;
        private List<BadgeResponse> dccBadges;
    }

    @Data
    @NoArgsConstructor
    public static class BadgeResponse {
        private Long timestamp;
        private String name;
        private String icon;
    }
}
