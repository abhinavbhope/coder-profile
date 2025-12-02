package com.coderprofile.codeprofile_backend.mappers;

import com.coderprofile.codeprofile_backend.DTO.*;
import com.coderprofile.codeprofile_backend.models.OpenSourceContribution;
import com.coderprofile.codeprofile_backend.models.ProjectRecommendation;
import com.coderprofile.codeprofile_backend.models.ProjectAnalysis;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class OpenSourceMapper {

    // Model to DTO mappings
    public OpenSourceRecommendationResponse toOpenSourceRecommendationResponse(OpenSourceContribution model) {
        if (model == null) {
            return new OpenSourceRecommendationResponse();
        }

        OpenSourceRecommendationResponse response = new OpenSourceRecommendationResponse();
        response.setUserId(model.getUserId());
        response.setStatus("COMPLETED");
        response.setRecommendations(toProjectRecommendationDtoList(model.getRecommendations()));
        response.setGeneratedAt(model.getGeneratedAt());
        response.setMessage("Open source recommendations generated successfully");

        // Add user profile summary
        if (model.getPrimaryDomains() != null || model.getTechStack() != null) {
            UserProfileSummaryDto userProfile = new UserProfileSummaryDto();
            userProfile.setPrimaryDomains(model.getPrimaryDomains());
            userProfile.setTechStack(model.getTechStack());
            userProfile.setArchitecturePatterns(model.getArchitecturePatterns());
            userProfile.setSkillLevel(model.getSkillLevel());
            response.setUserProfile(userProfile);
        }

        return response;
    }

    public List<ProjectRecommendationDto> toProjectRecommendationDtoList(List<ProjectRecommendation> recommendations) {
        if (recommendations == null) {
            return List.of();
        }

        return recommendations.stream()
                .map(this::toProjectRecommendationDto)
                .collect(Collectors.toList());
    }

    public ProjectRecommendationDto toProjectRecommendationDto(ProjectRecommendation model) {
        if (model == null) {
            return new ProjectRecommendationDto();
        }

        ProjectRecommendationDto dto = new ProjectRecommendationDto();

        // Basic project details
        dto.setProjectName(model.getProjectName());
        dto.setProjectUrl(model.getProjectUrl());
        dto.setOwner(model.getOwner());
        dto.setDescription(model.getDescription());
        dto.setStars(model.getStars());
        dto.setForks(model.getForks());
        dto.setOpenIssues(model.getOpenIssues());
        dto.setPrimaryLanguage(model.getPrimaryLanguage());
        dto.setTopics(model.getTopics());

        // AI Matching Outputs
        dto.setMatchReason(model.getMatchReason());
        dto.setContributionAreas(model.getContributionAreas());
        dto.setArchitectureAI(model.getArchitectureAI());
        dto.setKeyComponentsAI(model.getKeyComponentsAI());

        // Lightweight project analysis (backend)
        dto.setPrimaryArchitecture(model.getPrimaryArchitecture());
        dto.setKeyComponents(model.getKeyComponents());
        dto.setReadmeSummary(model.getReadmeSummary());
        dto.setRecentIssues(model.getRecentIssues());
        dto.setHasContributionGuidelines(model.getHasContributionGuidelines());

        // Raw GitHub structure (root only)
        dto.setRawStructure(model.getRawStructure());

        // Metadata
        dto.setAnalyzedAt(model.getAnalyzedAt());
        dto.setLastUpdated(model.getLastUpdated());

        return dto;
    }





    public ProjectAnalysisDto toProjectAnalysisDto(ProjectAnalysis model) {
        if (model == null) {
            return new ProjectAnalysisDto();
        }

        ProjectAnalysisDto dto = new ProjectAnalysisDto();
        dto.setPrimaryLanguage(model.getPrimaryLanguage());
        dto.setLanguages(model.getLanguages());
        dto.setTopics(model.getTopics());
        dto.setStars(model.getStars());
        dto.setForks(model.getForks());
        dto.setOpenIssues(model.getOpenIssues());

        // Simplified structure for frontend
        if (model.getRepositoryStructure() != null) {
            dto.setArchitecture(model.getRepositoryStructure().getPrimaryArchitecture());
            dto.setStructureQuality(model.getRepositoryStructure().getStructureQualityScore());
        }

        dto.setHasContributionGuidelines(model.getHasContributionGuidelines());
        dto.setReadmeSummary(model.getReadmeSummary());
        dto.setLastCommit(model.getLastCommit());

        // Calculate recent activity score
        dto.setRecentActivityScore(calculateRecentActivityScore(model));

        return dto;
    }

    private Integer calculateRecentActivityScore(ProjectAnalysis model) {
        int score = 0;

        // Activity based on last commit
        if (model.getLastCommit() != null) {
            long daysSinceLastCommit = java.time.Duration.between(
                    model.getLastCommit(), LocalDateTime.now()).toDays();
            if (daysSinceLastCommit < 30) score += 60;
            else if (daysSinceLastCommit < 90) score += 30;
            else if (daysSinceLastCommit < 180) score += 10;
        }

        // Activity based on open issues
        if (model.getOpenIssues() != null && model.getOpenIssues() > 0) {
            score += 20;
        }

        // Activity based on recent issues list
        if (model.getRecentIssues() != null && !model.getRecentIssues().isEmpty()) {
            score += 20;
        }

        return Math.min(score, 100);
    }

    // Status response mappings
    public RecommendationStatusResponse toRecommendationStatusResponse(OpenSourceContribution model, String status) {
        RecommendationStatusResponse response = new RecommendationStatusResponse();
        response.setUserId(model != null ? model.getUserId() : null);
        response.setStatus(status);
        response.setStartedAt(model != null ? model.getGeneratedAt() : LocalDateTime.now());
        response.setCompletedAt(LocalDateTime.now());
        response.setRecommendationsCount(model != null && model.getRecommendations() != null ?
                model.getRecommendations().size() : 0);

        switch (status) {
            case "COMPLETED":
                response.setMessage("Open source recommendations generated successfully");
                break;
            case "IN_PROGRESS":
                response.setMessage("Generating open source recommendations...");
                break;
            case "ERROR":
                response.setMessage("Failed to generate recommendations");
                break;
            default:
                response.setMessage("Unknown status");
        }

        return response;
    }

    public RecommendationStatusResponse toErrorStatusResponse(String userId, String errorMessage) {
        RecommendationStatusResponse response = new RecommendationStatusResponse();
        response.setUserId(userId);
        response.setStatus("ERROR");
        response.setStartedAt(LocalDateTime.now());
        response.setCompletedAt(LocalDateTime.now());
        response.setMessage(errorMessage);
        response.setRecommendationsCount(0);

        return response;
    }

    public ErrorResponse toErrorResponse(String error, String message, String path) {
        ErrorResponse response = new ErrorResponse();
        response.setError(error);
        response.setMessage(message);
        response.setPath(path);
        response.setTimestamp(System.currentTimeMillis());

        // Add helpful suggestions based on error type
        if (error.contains("NO_GITHUB_PROFILE")) {
            response.setSuggestion("Please connect your GitHub profile first");
        } else if (error.contains("RATE_LIMIT")) {
            response.setSuggestion("Please try again in a few minutes");
        } else {
            response.setSuggestion("Please try again or contact support");
        }

        return response;
    }
}