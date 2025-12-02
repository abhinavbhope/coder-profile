package com.coderprofile.codeprofile_backend.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GitHubSearchResultDto {
    private String name;
    private String fullName;
    private String htmlUrl;
    private String description;
    private String language;
    private Integer stargazersCount;
    private Integer forksCount;
    private Integer openIssuesCount;
    private List<String> topics;
    private String ownerLogin;
    private LocalDateTime updatedAt;
    private LocalDateTime pushedAt;
}