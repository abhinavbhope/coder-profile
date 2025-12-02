package com.coderprofile.codeprofile_backend.DTO;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true) // avoids errors from unexpected GitHub fields
public class GithubRepoDto {

    private String name;

    @JsonProperty("full_name")
    private String fullName;

    private String description;

    private String language;

    @JsonProperty("stargazers_count")
    private Integer stargazersCount;

    @JsonProperty("forks_count")
    private Integer forksCount;

    private Long size;  // in KB

    @JsonProperty("default_branch")
    private String defaultBranch;

    @JsonProperty("topics")
    private List<String> topics;

    // Custom enrichment fields (not from GitHub directly)
    private Map<String, Long> languages;
    private Integer commitCount30d;
    private Integer totalCommits;
}
