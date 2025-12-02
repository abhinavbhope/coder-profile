package com.coderprofile.codeprofile_backend.DTO;

import com.coderprofile.codeprofile_backend.DTO.ProjectRecommendationDto;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OpenSourceRecommendationResponse {
    private String userId;
    private String status; // GENERATED, IN_PROGRESS, COMPLETED, ERROR
    private List<ProjectRecommendationDto> recommendations;
    private LocalDateTime generatedAt;
    private String message;
    private UserProfileSummaryDto userProfile;
}