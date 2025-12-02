package com.coderprofile.codeprofile_backend.ClientApis;

import lombok.Data;
import java.util.List;

/**
 * INTERNAL USE - Criteria for GitHub Search API
 */
@Data
public class GithubSearchCriteria {

    private String primaryLanguage;
    private Double primaryLanguagePct;
    private List<String> languages;

    private List<String> detectedPatterns;
    private String primaryArchitecture;

    private List<RepoData> repositories;

    private Integer derivedScore;
    private String derivedLevel;
    private Integer publicRepoCount;
    private Integer totalStars;

    // FIX: Initialize with empty list
    private List<String> primaryDomains = List.of();
}
