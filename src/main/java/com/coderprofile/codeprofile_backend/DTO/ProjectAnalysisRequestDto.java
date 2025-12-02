package com.coderprofile.codeprofile_backend.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProjectAnalysisRequestDto {
    private String owner;
    private String repoName;
    private String fullName;
    private Boolean includeStructure = true;
    private Boolean includeReadme = true;
    private Boolean includeIssues = true;
}