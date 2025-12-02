package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CombinedInsightsResponse {
    private String githubUsername;
    private String leetcodeUsername;
    private String profileName;
    private GithubRawStatsResponse githubStats;
    private LeetcodeProfileDto leetcodeStats;
    private String aiInsights;  // ✅ Only primary combination gets this
}