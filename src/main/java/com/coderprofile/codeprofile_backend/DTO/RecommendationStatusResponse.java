package com.coderprofile.codeprofile_backend.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecommendationStatusResponse {
    private String userId;
    private String status; // IN_PROGRESS, COMPLETED, ERROR
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private String message;
    private Integer recommendationsCount;
    private Integer processedProjects;
    private Integer totalProjects;
}