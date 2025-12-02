package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class StructureSummary {
    private Integer totalRepos;
    private Integer analyzedRepos;
    private Boolean analysisComplete;
    private Double averageStructureQuality;
    private String dominantArchitecture;
    private LocalDateTime lastAnalysisTime;
}
