package com.coderprofile.codeprofile_backend.service;

import com.coderprofile.codeprofile_backend.DTO.CombinedInsightsResponse;
import com.coderprofile.codeprofile_backend.models.UserProfile;

import java.util.List;
import java.util.Optional;

public interface ProfileCombinationService {
    UserProfile.ProfileCombination addCombination(
            String userId,
            String githubUsername,
            String leetcodeUsername,
            String profileName,
            boolean makePrimary
    );

    List<UserProfile.ProfileCombination> getUserCombinations(String userId);
    void setPrimaryCombination(String userId, String combinationId);
    boolean canAddMoreCombinations(String userId);
    CombinedInsightsResponse getPrimaryCombinationInsights(String userId);

    // ✅ ADD THESE MISSING METHODS
    UserProfile.ProfileCombination updateCombination(
            String userId,
            String combinationId,
            String newProfileName,
            boolean makePrimary
    );

    void deleteCombination(String userId, String combinationId);
    UserProfile.ProfileCombination getCombinationById(String userId, String combinationId);
    Optional<UserProfile.ProfileCombination> getPrimaryCombo(String userId);
}