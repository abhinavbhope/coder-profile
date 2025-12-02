package com.coderprofile.codeprofile_backend.models;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@Document(collection = "leetcode_ratings")
public class LeetcodeRating {

    @Id
    private String id;

    @Indexed(unique = true)
    private String userId;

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

    @CreatedDate
    private LocalDateTime calculatedAt;
}
