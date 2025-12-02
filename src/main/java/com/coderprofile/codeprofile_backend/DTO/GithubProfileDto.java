package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
public class GithubProfileDto {
    private String githubUsername;
    private Integer publicRepoCount;
    private Integer followerCount;
    private Integer totalStars;
    private Integer lastYearCommits;
    private String primaryLanguage;
    private Double primaryLanguagePct;
    private List<RepoDto> repos;
    // ✅ ADD AI ENRICHMENT FIELDS
    private Integer derivedScore;
    private String derivedLevel;
    private LocalDateTime scoreCalculatedAt;
}