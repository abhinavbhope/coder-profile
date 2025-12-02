// SkillAssessmentDTO.java
package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import java.util.List;

@Data
public class SkillAssessmentDTO {
    private RadarChartDataDTO radarChart;
    private List<SkillMetricDTO> skillMetrics;
    private ImprovementPlanDTO improvementPlan;

    // ✅ Make all nested classes STATIC
    @Data
    public static class RadarChartDataDTO {
        private List<String> skillCategories;
        private List<Double> skillScores;
        private Double averageScore;
    }

    @Data
    public static class SkillMetricDTO {
        private String skillName;
        private Double score;
        private String level;
        private String trend;
        private String description;
    }

    @Data
    public static class ImprovementPlanDTO {
        private List<RecommendationDTO> immediateActions;
        private List<RecommendationDTO> longTermGoals;
        private List<LearningPathDTO> learningPaths;
    }

    @Data
    public static class RecommendationDTO {
        private String title;
        private String description;
        private String priority;
        private String estimatedTime;
    }

    @Data
    public static class LearningPathDTO {
        private String topic;
        private List<String> resources;
        private String targetSkillLevel;
        private String timeline;
    }
}