package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class ProfileSummary {
    private String githubUsername;
    private String profileName;
    private Integer publicRepoCount;
    private Integer followerCount;
    private Integer totalStars;
    private LocalDateTime lastSyncedAt;
    private StructureSummary structureAnalysis;
}
