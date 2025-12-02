package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import lombok.RequiredArgsConstructor;

@Data
@RequiredArgsConstructor
public class GithubFetchRequest {
    private String githubUsername;
    private String profileName;
    private boolean makePrimary = false;
}