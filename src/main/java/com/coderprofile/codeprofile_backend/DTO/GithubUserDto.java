package com.coderprofile.codeprofile_backend.DTO;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class GithubUserDto {
    private String login;
    @JsonProperty("public_repos")   // githubUsername
    private Integer publicRepos;
    private Integer followers;
}
