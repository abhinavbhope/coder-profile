package com.coderprofile.codeprofile_backend.models;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@Document(collection = "github_profiles")
@CompoundIndex(name = "score_user", def = "{'derivedScore':-1, 'userId':1}")
public class GithubProfile {

    @Id
    private String id;
    @Indexed(unique = true)
    private String userId;                 // → users.id
    private String githubUsername;
    private boolean isPrimary;        // ✅ Mark primary profile
    private String profileName;       // ✅ Custom name ("My Profile", "Friend's Profile")

    /* ------- TOP-LEVEL METRICS (queried / sorted) ------- */
    private Integer publicRepoCount;       // total public repos
    private Integer followerCount;
    private Integer totalStars;            // Σ stars of selected repos
    private Integer lastYearCommits;       // Σ commits of selected repos
    private String  primaryLanguage;       // canonical key
    private Double  primaryLanguagePct;
    private LocalDateTime createdAt;

    /* ------- DERIVED SCORE (0-100)  ------- */
    private Integer derivedScore;          // written by Gemini
    private String  derivedLevel;          // BEGINNER | INTERMEDIATE | ADVANCED | EXPERT
    private LocalDateTime scoreCalculatedAt;

    /* ------- SYNC CONTROL ------- */
    private LocalDateTime lastSyncedAt;
    private String  defaultBranchHeadSha;  // dirty-flag
    private Boolean visible = true;

    /* ------- REPOS WE ANALYSED (≤ 15) ------- */
    private List<RepoPrompt> repos;

    /* ------- INNER: what we send to Gemini ------- */
    @Data
    @NoArgsConstructor
    public static class RepoPrompt {
        private String repoName;
        private String primaryLanguage;   // canonical
        private Integer starCount;
        private RepositoryStructure repositoryStructure;  // 🆕 NEW
        private Double architectureScore;              // 🆕 NEW
        private Double codeOrganizationScore;          // 🆕 NEW
        private Double testingSetupScore;              // 🆕 NEW
        private List<String> detectedPatterns;         // 🆕 NEW
        private Integer forkCount;
        private Integer commitCount30d;
        private Integer totalCommits;
        private Boolean hasReadme;
        private Boolean hasTests;
        private Boolean hasDockerfile;
        private Boolean hasCi;
        private Long  repoSizeKb;
        private String topics;              // comma-separated GitHub topics
        // ----- Gemini answer cached -----
        private Integer qualityScore;       // 0-100
        private String  qualityReason;      // short English sentence
    }
}