package com.coderprofile.codeprofile_backend.controllers;

import com.coderprofile.codeprofile_backend.DTO.InDepthEnrichedProfileResponse;
import com.coderprofile.codeprofile_backend.security.JwtAuthenticationFilter;
import com.coderprofile.codeprofile_backend.service.InDepthEnrichedProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@RestController
@RequestMapping("/api/indepth/profiles")
@RequiredArgsConstructor
public class InDepthEnrichedProfileController {

    private final InDepthEnrichedProfileService inDepthEnrichedProfileService;

    /**
     * GET /api/profiles/enriched
     * Returns comprehensive in-depth enriched profile for the authenticated user
     * Uses primary GitHub and LeetCode profiles
     */
    @GetMapping("/enriched")
    public ResponseEntity<InDepthEnrichedProfileResponse> getInDepthEnrichedProfile() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !authentication.isAuthenticated()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            JwtAuthenticationFilter.AuthUser authUser = (JwtAuthenticationFilter.AuthUser) authentication.getPrincipal();
            String userId = authUser.id();

            log.info("🔍 Fetching in-depth enriched profile for user: {}", userId);

            // Check if user has complete data for analysis
            if (!inDepthEnrichedProfileService.hasCompleteDataForAnalysis(userId)) {
                return ResponseEntity.status(HttpStatus.PRECONDITION_FAILED)
                        .body(createErrorResponse("Incomplete data for analysis. Please ensure both GitHub and LeetCode profiles are enriched."));
            }

            InDepthEnrichedProfileResponse response = inDepthEnrichedProfileService.getInDepthEnrichedProfile(userId);
            log.info("✅ Successfully retrieved in-depth enriched profile for user: {}", userId);

            return ResponseEntity.ok(response);

        } catch (IllegalStateException e) {
            log.warn("Profile data not found: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(createErrorResponse(e.getMessage()));
        } catch (Exception e) {
            log.error("❌ Error fetching in-depth enriched profile: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Internal server error while fetching enriched profile"));
        }
    }

    /**
     * GET /api/profiles/enriched/specific
     * Returns in-depth enriched profile for specific GitHub and LeetCode usernames
     * Query parameters: githubUsername, leetcodeUsername
     */
    @GetMapping("/enriched/specific")
    public ResponseEntity<InDepthEnrichedProfileResponse> getInDepthEnrichedProfileSpecific(
            @RequestParam String githubUsername,
            @RequestParam String leetcodeUsername) {

        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !authentication.isAuthenticated()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            JwtAuthenticationFilter.AuthUser authUser = (JwtAuthenticationFilter.AuthUser) authentication.getPrincipal();
            String userId = authUser.id();

            log.info("🔍 Fetching in-depth enriched profile for user: {}, GitHub: {}, LeetCode: {}",
                    userId, githubUsername, leetcodeUsername);

            InDepthEnrichedProfileResponse response = inDepthEnrichedProfileService
                    .getInDepthEnrichedProfile(userId, githubUsername, leetcodeUsername);

            log.info("✅ Successfully retrieved specific in-depth enriched profile for user: {}", userId);
            return ResponseEntity.ok(response);

        } catch (IllegalStateException e) {
            log.warn("Specific profile data not found: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(createErrorResponse(e.getMessage()));
        } catch (Exception e) {
            log.error("❌ Error fetching specific in-depth enriched profile: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Internal server error while fetching specific enriched profile"));
        }
    }

    /**
     * GET /api/profiles/enriched/status
     * Returns whether user has complete data for in-depth analysis
     */
    @GetMapping("/enriched/status")
    public ResponseEntity<EnrichmentStatusResponse> getEnrichmentStatus() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !authentication.isAuthenticated()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            JwtAuthenticationFilter.AuthUser authUser = (JwtAuthenticationFilter.AuthUser) authentication.getPrincipal();
            String userId = authUser.id();

            boolean hasCompleteData = inDepthEnrichedProfileService.hasCompleteDataForAnalysis(userId);

            EnrichmentStatusResponse response = new EnrichmentStatusResponse();
            response.setUserId(userId);
            response.setHasCompleteData(hasCompleteData);
            response.setMessage(hasCompleteData ?
                    "Ready for in-depth analysis" :
                    "Incomplete data. Please ensure both GitHub and LeetCode profiles are enriched.");
            response.setTimestamp(java.time.LocalDateTime.now());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error checking enrichment status: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * POST /api/profiles/enriched/refresh
     * Triggers a refresh of the enriched profile data
     * Note: This would typically trigger re-enrichment through Kafka
     */
    @PostMapping("/enriched/refresh")
    public ResponseEntity<RefreshResponse> refreshEnrichedProfile() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !authentication.isAuthenticated()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            JwtAuthenticationFilter.AuthUser authUser = (JwtAuthenticationFilter.AuthUser) authentication.getPrincipal();
            String userId = authUser.id();

            log.info("🔄 Refresh requested for in-depth enriched profile, user: {}", userId);

            // In a real implementation, this would trigger re-enrichment through Kafka
            // For now, we'll return a success response
            RefreshResponse response = new RefreshResponse();
            response.setUserId(userId);
            response.setStatus("REFRESH_TRIGGERED");
            response.setMessage("Profile refresh has been triggered. Please check back in a few minutes.");
            response.setTimestamp(java.time.LocalDateTime.now());

            return ResponseEntity.accepted().body(response);

        } catch (Exception e) {
            log.error("Error triggering profile refresh: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ========== HELPER METHODS ==========

    private InDepthEnrichedProfileResponse createErrorResponse(String errorMessage) {
        InDepthEnrichedProfileResponse errorResponse = new InDepthEnrichedProfileResponse();
        errorResponse.setSuccess(false);
        errorResponse.setMessage(errorMessage);
        return errorResponse;
    }

    // ========== INNER RESPONSE CLASSES ==========

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class EnrichmentStatusResponse {
        private String userId;
        private boolean hasCompleteData;
        private String message;
        private java.time.LocalDateTime timestamp;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class RefreshResponse {
        private String userId;
        private String status;
        private String message;
        private java.time.LocalDateTime timestamp;
    }
}