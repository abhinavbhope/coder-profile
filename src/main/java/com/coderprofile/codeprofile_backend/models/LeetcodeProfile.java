package com.coderprofile.codeprofile_backend.models;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@Document(collection = "leetcode_profiles")
public class LeetcodeProfile {
    @Id
    private String id;

    @Indexed(unique = true)
    private String userId;
    private String leetcodeUsername;
    private String profileUrl;
    private boolean isPrimary = false;

    // Ranking / reputation (if available)
    private Integer ranking;
    private Integer reputation;

    // Problem / submission stats
    private ProblemStats problemStats;

    // Percentile / comparative stats
    private List<BeatStats> beatStats;

    // Contest summary (no history)
    private ContestSummary contestSummary;

    // Topics solved
    private List<ProblemTopic> allTopics;

    // Activity / calendar
    private ActivityData activityData;

    // Sync info
    private LocalDateTime lastSyncedAt;
    private Boolean isActive = true;

    @CreatedDate
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    // ===== Inner classes / new ones =====

    @Data
    @NoArgsConstructor
    public static class ProblemStats {
        private Integer totalSolved;
        private Integer easySolved;
        private Integer mediumSolved;
        private Integer hardSolved;
        private Integer totalSubmissions;
        private Integer acceptedSubmissions;
    }

    @Data
    @NoArgsConstructor
    public static class BeatStats {
        private String difficulty;      // "Easy", "Medium", "Hard"
        private Double percentage;      // percentile (how user compares)
    }

    @Data
    @NoArgsConstructor
    public static class ContestSummary {
        private Integer attendedContestsCount;
        private Double rating;
        private Integer globalRanking;
        private Integer totalParticipants;
        private Double topPercentage;
    }

    @Data
    @NoArgsConstructor
    public static class ProblemTopic {
        private String topicName;
        private String topicSlug;
        private Integer solvedCount;
    }

    @Data
    @NoArgsConstructor
    public static class ActivityData {
        private List<Integer> activeYears;
        private Integer streak;
        private Integer totalActiveDays;
        private Map<String, Integer> submissionCalendar;  // date → count
        private List<Badge> dccBadges;  // daily challenge or badges
    }

    @Data
    @NoArgsConstructor
    public static class Badge {
        private Long timestamp;
        private String name;
        private String icon;
    }
}