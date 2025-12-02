package com.coderprofile.codeprofile_backend.models;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@Document(collection = "users")
public class UserProfile {
    @Id
    private String id;

    // 🔐 Authentication
    @Indexed(unique = true)
    private String email;
    private String googleId;
    private String githubId;
    private String linkedinId;
    private AuthProvider authProvider = AuthProvider.GOOGLE;

    // 👤 Profile Info
    private String fullName;
    private String profilePictureUrl;
    private String location;

    // 🔗 GitHub Connection
    @Indexed
    private String githubUsername;
    private Boolean isGithubConnected = false;
    private LocalDateTime githubLastSynced;

    // 🔗 LeetCode Connection
    @Indexed
    private String leetcodeUsername;
    private Boolean isLeetcodeConnected = false;
    private LocalDateTime leetcodeLastSynced;

    // 💼 Job Preferences
    private List<String> preferredRoles;
    private List<String> preferredLocations;
    private JobType jobType;

    // 📊 Scoring & Ratings
    private SkillRating overallRating;
    private Integer githubContributionScore = 0;
    private Integer leetcodePerformanceScore = 0;
    private Integer streakCount = 0;

    // ⏱️ Timestamps
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();
    private LocalDateTime lastLoginAt = LocalDateTime.now();

    // ✅ Status
    private Boolean isActive = true;

    // ================== ENUMS ==================
    public enum AuthProvider {
        GOOGLE, GITHUB, LINKEDIN, EMAIL_PASSWORD
    }

    public enum JobType {
        FULL_TIME, PART_TIME, INTERN, FREELANCE
    }

    public enum SkillCategory {
        BACKEND, FRONTEND, DATABASE, CLOUD, DEVOPS, ALGORITHMS, DATA_SCIENCE, MOBILE, OTHER
    }

    // ================== EMBEDDED CLASSES ==================
    @Data
    @NoArgsConstructor
    public static class SkillRating {
        private Double overallScore;
        private String skillLevel;       // BEGINNER, INTERMEDIATE, ADVANCED, EXPERT
        private String primaryRole;      // BACKEND_ENGINEER, FULL_STACK, etc.
        private List<Skill> topSkills;
        private List<String> strengths;
        private List<String> improvementAreas;
        private LocalDateTime lastCalculated;
    }

    @Data
    @NoArgsConstructor
    public static class Skill {
        private String name;
        private Double score;
        private SkillCategory category;
        private Integer experienceLevel;
    }
    // Add to UserProfile.java
    @Data
    @NoArgsConstructor
    public static class ProfileCombination {
        private String combinationId;
        private String githubUsername;
        private String leetcodeUsername;
        private String profileName;
        private boolean isPrimary;
        private LocalDateTime analyzedAt;

        // Quick stats for display
        private Integer githubPublicRepos;
        private Integer githubFollowers;
        private Integer leetcodeTotalSolved;
        private Integer leetcodeRanking;
    }

    // Add this field to UserProfile class
    private List<ProfileCombination> analyzedCombinations = new ArrayList<>();
}
