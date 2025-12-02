package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
public class LeetcodeRatingDto {
    private String leetcodeUsername;

    // 🎯 Scores
    private Double overallScore;
    private Double problemSolvingScore;
    private Double algorithmScore;
    private Double dataStructureScore;
    private Double contestPerformanceScore;

    // 🎯 Analysis
    private String skillLevel;
    private String primarySpecialization;
    private List<String> strengths;
    private List<String> improvementAreas;
    private List<String> recommendedTopics;
    private String detailedAnalysis;

    private LocalDateTime calculatedAt;
}