package com.coderprofile.codeprofile_backend.controllers;

import com.coderprofile.codeprofile_backend.DTO.*;
import com.coderprofile.codeprofile_backend.mappers.OpenSourceMapper;
import com.coderprofile.codeprofile_backend.models.OpenSourceContribution;
import com.coderprofile.codeprofile_backend.security.JwtAuthenticationFilter;
import com.coderprofile.codeprofile_backend.serviceImpl.OpenSourceRecommendationService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/opensource")
@RequiredArgsConstructor
public class OpenSourceController {

    private final OpenSourceRecommendationService openSourceService;
    private final OpenSourceMapper mapper;

    // ---------------------------------------------------------
    // 1) START RECOMMENDATION JOB (ASYNC)
    // ---------------------------------------------------------
    @PostMapping("/generate")
    public ResponseEntity<?> generate(
            @RequestBody GenerateRecommendationsRequest req,
            @AuthenticationPrincipal JwtAuthenticationFilter.AuthUser authUser
    ) {
        try {
            String userId = authUser.id();
            log.info("🚀 User {} requested new open-source recommendation job", userId);

            // Create job
            String jobId = openSourceService.createJob(userId);

            // Start async pipeline
            openSourceService.startAsyncRecommendationJob(jobId, userId, req.getMaxRecommendations());

            // Return response in same format as other controllers
            return ResponseEntity.ok(Map.of(
                    "jobId", jobId
            ));

        } catch (Exception e) {
            log.error("❌ Failed to start job: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "error", e.getMessage()
            ));
        }
    }

    // ---------------------------------------------------------
    // 2) GET JOB STATUS
    // ---------------------------------------------------------
    @GetMapping("/status/{jobId}")
    public ResponseEntity<?> getStatus(
            @PathVariable String jobId,
            @AuthenticationPrincipal JwtAuthenticationFilter.AuthUser authUser
    ) {
        log.info("📊 Checking job status for user {} jobId {}", authUser.id(), jobId);

        try {
            OpenSourceContribution job = openSourceService.getJobStatus(jobId);

            // ✅ Fix: Handle null values properly
            Map<String, Object> response = new HashMap<>();
            response.put("jobId", job.getJobId());
            response.put("status", job.getStatus() != null ? job.getStatus() : "UNKNOWN");
            response.put("errorMessage", job.getErrorMessage() != null ? job.getErrorMessage() : "");
            response.put("lastUpdated", job.getLastUpdated() != null ? job.getLastUpdated() : LocalDateTime.now());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Status check error: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(Map.of(
                    "error", e.getMessage()
            ));
        }
    }

    // ---------------------------------------------------------
    // 3) GET FINAL RECOMMENDATIONS FOR COMPLETED JOB
    // ---------------------------------------------------------
    @GetMapping("/result/{jobId}")
    public ResponseEntity<?> getResults(
            @PathVariable String jobId,
            @AuthenticationPrincipal JwtAuthenticationFilter.AuthUser authUser
    ) {
        log.info("📦 Fetching results for job {} by user {}", jobId, authUser.id());

        try {
            OpenSourceContribution job = openSourceService.getJobStatus(jobId);

            if (!"COMPLETED".equals(job.getStatus())) {
                return ResponseEntity.badRequest().body(Map.of(
                        "error", "Job has not completed yet",
                        "status", job.getStatus()
                ));
            }

            return ResponseEntity.ok(
                    mapper.toOpenSourceRecommendationResponse(job)
            );

        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of(
                    "error", e.getMessage()
            ));
        }
    }

    // ---------------------------------------------------------
    // 4) DELETE USER RECOMMENDATIONS
    // ---------------------------------------------------------
    @DeleteMapping("/recommendations")
    public ResponseEntity<?> deleteRecommendations(
            @AuthenticationPrincipal JwtAuthenticationFilter.AuthUser authUser
    ) {
        String userId = authUser.id();
        log.info("🗑️ Deleting recommendations for user {}", userId);

        try {
            openSourceService.deleteRecommendations(userId);
            return ResponseEntity.ok(Map.of(
                    "message", "Recommendations deleted successfully",
                    "userId", userId
            ));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of(
                    "error", e.getMessage()
            ));
        }
    }

    // ---------------------------------------------------------
    // 5) HEALTH CHECK
    // ---------------------------------------------------------
    @GetMapping("/health")
    public ResponseEntity<?> health() {
        return ResponseEntity.ok(Map.of(
                "service", "opensource",
                "status", "healthy"
        ));
    }

    // ---------------------------------------------------------
    // 6) GET SAVED RECOMMENDATIONS FOR USER
    // ---------------------------------------------------------
    @GetMapping("/saved")
    public ResponseEntity<?> getSavedRecommendations(
            @AuthenticationPrincipal JwtAuthenticationFilter.AuthUser authUser
    ) {
        String userId = authUser.id();
        log.info("📦 Fetching saved open-source recommendations for user {}", userId);

        try {
            OpenSourceContribution contribution = openSourceService.getSavedRecommendations(userId);
            if (contribution == null) {
                return ResponseEntity.ok(Map.of(
                        "userId", userId,
                        "recommendations", List.of(),
                        "message", "No saved recommendations found"
                ));
            }

            return ResponseEntity.ok(
                    mapper.toOpenSourceRecommendationResponse(contribution)
            );

        } catch (Exception e) {
            log.error("❌ Error fetching saved recommendations: {}", e.getMessage());
            return ResponseEntity.internalServerError().body(Map.of(
                    "error", e.getMessage()
            ));
        }
    }
}