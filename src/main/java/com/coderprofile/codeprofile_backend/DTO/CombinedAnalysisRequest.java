package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CombinedAnalysisRequest {
    private String githubUsername;
    private String leetcodeUsername;
    private String profileName;
    private boolean makePrimary;
}

