package com.coderprofile.codeprofile_backend.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GenerateRecommendationsRequest {
    private boolean forceRefresh = false;
    // Optional: user preferences
    private Integer maxRecommendations = 5;
    private Boolean analyzeStructures = true; // Whether to analyze project structures
}