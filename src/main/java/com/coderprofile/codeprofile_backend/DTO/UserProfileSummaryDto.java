package com.coderprofile.codeprofile_backend.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileSummaryDto {
    private List<String> primaryDomains;
    private List<String> techStack;
    private List<String> architecturePatterns;
    private String skillLevel;
    private Integer skillScore;
}