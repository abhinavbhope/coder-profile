package com.coderprofile.codeprofile_backend.models;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@Document(collection = "open_source_contributions")
public class OpenSourceContribution {

    @Id
    private String id;

    // Every job has a unique jobId
    @Indexed(unique = true)
    private String jobId;

    @Indexed
    private String userId;

    // User Profile (after GitHub analysis)
    private List<String> primaryDomains;
    private List<String> techStack;
    private List<String> architecturePatterns;
    private String skillLevel;

    // Final lightweight AI recommendations
    private List<ProjectRecommendation> recommendations;

    // Job Metadata
    private String status;         // PENDING, IN_PROGRESS, FAILED, COMPLETED, etc.
    private String errorMessage;

    private LocalDateTime createdAt;
    private LocalDateTime lastUpdated;
    private LocalDateTime generatedAt;
}
