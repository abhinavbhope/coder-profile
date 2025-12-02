package com.coderprofile.codeprofile_backend.service;

import com.coderprofile.codeprofile_backend.DTO.InDepthEnrichedProfileResponse;

public interface InDepthEnrichedProfileService {

    /**
     * Get comprehensive in-depth enriched profile for a user's PRIMARY combination
     */
    InDepthEnrichedProfileResponse getInDepthEnrichedProfile(String userId);

    /**
     * Get in-depth enriched profile for specific combination
     */
    InDepthEnrichedProfileResponse getInDepthEnrichedProfile(String userId, String combinationId);

    /**
     * Check if user has complete data for in-depth analysis for primary combination
     */
    boolean hasCompleteDataForAnalysis(String userId);

    /**
     * Check if specific combination has complete data for analysis
     */
    boolean hasCompleteDataForAnalysis(String userId, String combinationId);
    // InDepthEnrichedProfileService.java
    InDepthEnrichedProfileResponse getInDepthEnrichedProfile(String userId,
                                                             String githubUsername,
                                                             String leetcodeUsername);
}