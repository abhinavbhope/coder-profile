package com.coderprofile.codeprofile_backend.serviceImpl;

import com.coderprofile.codeprofile_backend.DTO.CombinedInsightsResponse;
import com.coderprofile.codeprofile_backend.DTO.GithubRawStatsResponse;
import com.coderprofile.codeprofile_backend.DTO.LeetcodeProfileDto;
import com.coderprofile.codeprofile_backend.models.GithubProfile;
import com.coderprofile.codeprofile_backend.models.UserProfile;
import com.coderprofile.codeprofile_backend.repository.GithubProfileRepository;
import com.coderprofile.codeprofile_backend.repository.UserProfileRepository;
import com.coderprofile.codeprofile_backend.service.GithubFetchService;
import com.coderprofile.codeprofile_backend.service.LeetcodeProfileService;
import com.coderprofile.codeprofile_backend.service.ProfileCombinationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileCombinationServiceImpl implements ProfileCombinationService {

    private final UserProfileRepository userProfileRepository;
    private final GithubProfileRepository githubProfileRepository;
    private final GithubFetchService githubFetchService;
    private final LeetcodeProfileService leetcodeProfileService;

    private static class CombinationValidationResult {

        private final boolean exists;
        private final boolean wasEnriched;
        private final UserProfile.ProfileCombination existingCombination;

        public CombinationValidationResult(boolean exists, boolean wasEnriched,
                                           UserProfile.ProfileCombination existingCombination) {
            this.exists = exists;
            this.wasEnriched = wasEnriched;
            this.existingCombination = existingCombination;
        }

        public boolean exists() { return exists; }
        public boolean wasEnriched() { return wasEnriched; }
        public UserProfile.ProfileCombination getExistingCombination() { return existingCombination; }
    }

    private static final int MAX_COMBINATIONS = 5;
    @Override
    @Transactional
    public UserProfile.ProfileCombination addCombination(String userId, String githubUsername,
                                                         String leetcodeUsername, String profileName,
                                                         boolean makePrimary) {

        log.info("🔄 STARTING addCombination - User: {}, GitHub: {}, LeetCode: {}",
                userId, githubUsername, leetcodeUsername);

        // ✅ STEP 1: Validate inputs
        if (githubUsername == null || githubUsername.trim().isEmpty()) {
            throw new IllegalArgumentException("GitHub username cannot be empty");
        }
        if (leetcodeUsername == null || leetcodeUsername.trim().isEmpty()) {
            throw new IllegalArgumentException("LeetCode username cannot be empty");
        }

        // ✅ STEP 2: Check for duplicate combination with enrichment status
        CombinationValidationResult validationResult = validateCombination(userId, githubUsername, leetcodeUsername);

        if (validationResult.exists()) {
            UserProfile.ProfileCombination existing = validationResult.getExistingCombination();

            // Check if it was previously enriched
            boolean wasEnriched = checkIfPreviouslyEnriched(userId, githubUsername, leetcodeUsername);

            log.warn("⚠️ DUPLICATE: Combination already exists - GitHub: {}, LeetCode: {}, Previously Enriched: {}",
                    githubUsername, leetcodeUsername, wasEnriched);

            String errorMessage = "Profile combination already exists:\n" +
                    "• GitHub: " + githubUsername + "\n" +
                    "• LeetCode: " + leetcodeUsername + "\n" +
                    "• Profile Name: " + existing.getProfileName() + "\n" +
                    "• Previously Enriched: " + (wasEnriched ? "Yes" : "No") + "\n\n" +
                    "Please use different username combinations or update the existing profile.";

            throw new IllegalStateException(errorMessage);
        }

        // ✅ STEP 3: Get or Create User Profile (FIXED: Removed duplicate)
        UserProfile userProfile = userProfileRepository.findById(userId)
                .orElseGet(() -> createNewUserProfile(userId));
        log.info("✅ User profile found/created: {}", userId);

        // ✅ STEP 4: Check combination limit (FIXED: Removed duplicate check)
        int currentCombinations = userProfile.getAnalyzedCombinations() != null ?
                userProfile.getAnalyzedCombinations().size() : 0;
        log.info("📊 Current combinations: {}/{}", currentCombinations, MAX_COMBINATIONS);

        if (!canAddMoreCombinations(userId)) {
            log.error("❌ Combination limit reached: {}", MAX_COMBINATIONS);
            throw new IllegalStateException("Maximum " + MAX_COMBINATIONS + " profile combinations allowed");
        }
        log.info("✅ User can add more combinations");

        // ✅ STEP 5: Fetch and save GitHub profile
        try {
            log.info("🔄 Fetching GitHub profile: {}", githubUsername);
            githubFetchService.fetchAndSave(githubUsername, userId, profileName, false);
            log.info("✅ GitHub profile fetched and saved: {}", githubUsername);
        } catch (Exception e) {
            log.error("❌ GitHub fetch error for {}: {}", githubUsername, e.getMessage());
            throw new IllegalStateException("Failed to fetch GitHub profile: " + e.getMessage());
        }

        // ✅ STEP 6: Fetch and save LeetCode profile
        try {
            log.info("🔄 Fetching LeetCode profile: {}", leetcodeUsername);
            leetcodeProfileService.fetchAndSaveLeetcodeProfile(userId, leetcodeUsername);
            log.info("✅ LeetCode profile fetched and saved: {}", leetcodeUsername);
        } catch (Exception e) {
            log.error("❌ LeetCode fetch error for {}: {}", leetcodeUsername, e.getMessage());
            throw new IllegalStateException("Failed to fetch LeetCode profile: " + e.getMessage());
        }

        // ✅ STEP 7: Verify GitHub profile was saved
        GithubProfile githubProfile;
        try {
            log.info("🔄 Retrieving saved GitHub profile: {}", githubUsername);
            githubProfile = githubProfileRepository.findByUserIdAndGithubUsername(userId, githubUsername)
                    .orElseThrow(() -> new IllegalStateException("GitHub profile not found after save"));
            log.info("✅ GitHub stats retrieved - Repos: {}, Followers: {}",
                    githubProfile.getPublicRepoCount(), githubProfile.getFollowerCount());
        } catch (Exception e) {
            log.error("❌ GitHub profile retrieval failed: {}", e.getMessage());
            throw e;
        }

        // ✅ STEP 8: Get LeetCode profile
        LeetcodeProfileDto leetcodeProfile;
        try {
            log.info("🔄 Attempting to get SPECIFIC LeetCode profile - User: {}, Username: {}", userId, leetcodeUsername);
            leetcodeProfile = leetcodeProfileService.getLeetcodeProfile(userId, leetcodeUsername);
            log.info("✅ SUCCESS: Retrieved specific LeetCode profile: {}", leetcodeProfile.getLeetcodeUsername());
            log.info("📊 LeetCode stats - Ranking: {}, Total Solved: {}",
                    leetcodeProfile.getRanking(),
                    leetcodeProfile.getProblemStats() != null ? leetcodeProfile.getProblemStats().getTotalSolved() : "N/A");
        } catch (Exception e) {
            log.warn("⚠️ Failed to get specific LeetCode profile '{}': {}", leetcodeUsername, e.getMessage());
            log.info("🔄 Falling back to first LeetCode profile");
            leetcodeProfile = leetcodeProfileService.getLeetcodeProfile(userId);
            log.info("✅ Using first LeetCode profile: {}", leetcodeProfile.getLeetcodeUsername());
        }

        // ✅ STEP 9: Create and save the combination
        UserProfile.ProfileCombination combination = createAndSaveCombination(
                userProfile, githubUsername, leetcodeUsername, profileName,
                githubProfile, leetcodeProfile, makePrimary
        );

        log.info("🎉 SUCCESS: Added profile combination for user {}: GitHub {} + LeetCode {}",
                userId, githubUsername, leetcodeUsername);

        return combination;
    }

    // ✅ ADDED: Missing helper methods
    private CombinationValidationResult validateCombination(String userId, String githubUsername, String leetcodeUsername) {
        Optional<UserProfile> userProfile = userProfileRepository.findById(userId);

        if (userProfile.isPresent() && userProfile.get().getAnalyzedCombinations() != null) {
            for (UserProfile.ProfileCombination existing : userProfile.get().getAnalyzedCombinations()) {
                if (existing != null &&
                        existing.getGithubUsername() != null &&
                        existing.getLeetcodeUsername() != null) {

                    boolean githubMatch = existing.getGithubUsername().equalsIgnoreCase(githubUsername);
                    boolean leetcodeMatch = existing.getLeetcodeUsername().equalsIgnoreCase(leetcodeUsername);

                    if (githubMatch && leetcodeMatch) {
                        boolean wasEnriched = checkIfPreviouslyEnriched(userId, githubUsername, leetcodeUsername);
                        return new CombinationValidationResult(true, wasEnriched, existing);
                    }
                }
            }
        }
        return new CombinationValidationResult(false, false, null);
    }

    private boolean checkIfPreviouslyEnriched(String userId, String githubUsername, String leetcodeUsername) {
        // Check if this combination was previously enriched
        // You can implement this based on your enrichment tracking
        try {
            Optional<UserProfile> userProfile = userProfileRepository.findById(userId);
            if (userProfile.isPresent()) {
                return userProfile.get().getAnalyzedCombinations().stream()
                        .filter(combination -> combination != null &&
                                combination.getGithubUsername() != null &&
                                combination.getLeetcodeUsername() != null &&
                                combination.getGithubUsername().equalsIgnoreCase(githubUsername) &&
                                combination.getLeetcodeUsername().equalsIgnoreCase(leetcodeUsername))
                        .anyMatch(combination -> {
                            // Check enrichment indicators - adjust based on your business logic
                            return combination.getAnalyzedAt() != null &&
                                    combination.getAnalyzedAt().isAfter(LocalDateTime.now().minusMonths(1));
                        });
            }
        } catch (Exception e) {
            log.warn("⚠️ Could not determine enrichment status: {}", e.getMessage());
        }
        return false;
    }

    private UserProfile createNewUserProfile(String userId) {
        log.info("🔄 User profile not found, creating new one for: {}", userId);
        UserProfile newProfile = new UserProfile();
        newProfile.setId(userId);
        newProfile.setAnalyzedCombinations(new ArrayList<>());
        UserProfile savedProfile = userProfileRepository.save(newProfile);
        log.info("✅ Created new user profile: {}", userId);
        return savedProfile;
    }

    private UserProfile.ProfileCombination createAndSaveCombination(
            UserProfile userProfile, String githubUsername, String leetcodeUsername,
            String profileName, GithubProfile githubProfile, LeetcodeProfileDto leetcodeProfile,
            boolean makePrimary) {

        // Initialize combinations list if null
        if (userProfile.getAnalyzedCombinations() == null) {
            log.info("🔄 Initializing empty combinations list");
            userProfile.setAnalyzedCombinations(new ArrayList<>());
        }

        // Create combination
        log.info("🔄 Creating combination object");
        UserProfile.ProfileCombination combination = new UserProfile.ProfileCombination();
        String combinationId = UUID.randomUUID().toString();
        combination.setCombinationId(combinationId);
        combination.setGithubUsername(githubUsername);
        combination.setLeetcodeUsername(leetcodeUsername);
        combination.setProfileName(profileName != null ? profileName : githubUsername);
        combination.setAnalyzedAt(LocalDateTime.now());
        log.info("✅ Combination object created: {}", combinationId);

        // Set quick stats
        log.info("🔄 Setting quick stats");
        combination.setGithubPublicRepos(githubProfile.getPublicRepoCount());
        combination.setGithubFollowers(githubProfile.getFollowerCount());

        if (leetcodeProfile.getProblemStats() != null) {
            combination.setLeetcodeTotalSolved(leetcodeProfile.getProblemStats().getTotalSolved());
            log.info("📊 LeetCode problems solved: {}", leetcodeProfile.getProblemStats().getTotalSolved());
        } else {
            log.warn("⚠️ LeetCode problem stats are null");
            combination.setLeetcodeTotalSolved(0);
        }

        combination.setLeetcodeRanking(leetcodeProfile.getRanking());
        log.info("📊 LeetCode ranking: {}", leetcodeProfile.getRanking());

        // Handle primary setting
        log.info("🔄 Handling primary setting - MakePrimary: {}", makePrimary);
        if (makePrimary) {
            int primaryCountBefore = (int) userProfile.getAnalyzedCombinations().stream()
                    .filter(c -> c != null && c.isPrimary())
                    .count();
            log.info("📊 Primary combinations before: {}", primaryCountBefore);

            userProfile.getAnalyzedCombinations().forEach(c -> {
                if (c != null) c.setPrimary(false);
            });

            int primaryCountAfter = (int) userProfile.getAnalyzedCombinations().stream()
                    .filter(c -> c != null && c.isPrimary())
                    .count();
            log.info("📊 Primary combinations after reset: {}", primaryCountAfter);
        }
        combination.setPrimary(makePrimary);
        log.info("✅ Primary status set to: {}", makePrimary);

        // Save combination
        log.info("🔄 Adding combination to user profile");
        userProfile.getAnalyzedCombinations().add(combination);

        try {
            userProfileRepository.save(userProfile);
            log.info("✅ Combination successfully saved to database");

            // Verify save
            UserProfile savedProfile = userProfileRepository.findById(userProfile.getId())
                    .orElseThrow(() -> new IllegalStateException("User profile not found after save"));
            int finalCombinationCount = savedProfile.getAnalyzedCombinations().size();
            log.info("📊 Final combination count: {}", finalCombinationCount);

        } catch (Exception e) {
            log.error("❌ Failed to save combination: {}", e.getMessage());
            throw new IllegalStateException("Failed to save combination: " + e.getMessage());
        }

        return combination;
    }

    // ... rest of your existing methods remain the same
    @Override
    public List<UserProfile.ProfileCombination> getUserCombinations(String userId) {
        UserProfile userProfile = userProfileRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException("User profile not found"));
        return userProfile.getAnalyzedCombinations();
    }

    @Override
    @Transactional
    public void setPrimaryCombination(String userId, String combinationId) {
        UserProfile userProfile = userProfileRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException("User profile not found"));

        // Unset all primary first
        userProfile.getAnalyzedCombinations().forEach(c -> c.setPrimary(false));

        // Set the specified one as primary
        userProfile.getAnalyzedCombinations().stream()
                .filter(c -> c.getCombinationId().equals(combinationId))
                .findFirst()
                .ifPresent(c -> c.setPrimary(true));

        userProfileRepository.save(userProfile);
        log.info("Set primary combination {} for user {}", combinationId, userId);
    }

    @Override
    public boolean canAddMoreCombinations(String userId) {
        UserProfile userProfile = userProfileRepository.findById(userId)
                .orElseGet(() -> {
                    // If user profile doesn't exist, they can definitely add combinations
                    log.info("🔄 User profile not found for limit check, assuming no combinations: {}", userId);
                    UserProfile newProfile = new UserProfile();
                    newProfile.setId(userId);
                    newProfile.setAnalyzedCombinations(new ArrayList<>());
                    return userProfileRepository.save(newProfile);
                });

        int combinationCount = userProfile.getAnalyzedCombinations() != null ?
                userProfile.getAnalyzedCombinations().size() : 0;

        boolean canAdd = combinationCount < MAX_COMBINATIONS;
        log.info("📊 Combination check: {}/{} - Can add: {}", combinationCount, MAX_COMBINATIONS, canAdd);

        return canAdd;
    }

    @Override
    public CombinedInsightsResponse getPrimaryCombinationInsights(String userId) {
        UserProfile userProfile = userProfileRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException("User profile not found"));

        // ✅ Find the PRIMARY combination only
        UserProfile.ProfileCombination primaryCombination = userProfile.getAnalyzedCombinations().stream()
                .filter(UserProfile.ProfileCombination::isPrimary)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No primary combination set"));

        // Get GitHub stats for the primary combination
        GithubProfile githubProfile = githubProfileRepository.findByUserIdAndGithubUsername(
                        userId, primaryCombination.getGithubUsername())
                .orElseThrow(() -> new IllegalStateException("GitHub profile not found"));

        GithubRawStatsResponse githubStats = mapToGithubRawStats(githubProfile);

        // ✅ Get LeetCode stats for the SPECIFIC username in primary combination
        LeetcodeProfileDto leetcodeStats = leetcodeProfileService.getLeetcodeProfile(
                userId, primaryCombination.getLeetcodeUsername());

        // ✅ Generate AI insights ONLY for the primary combination
        String aiInsights = generateAiInsights(githubStats, leetcodeStats);

        CombinedInsightsResponse response = new CombinedInsightsResponse();
        response.setGithubUsername(primaryCombination.getGithubUsername());
        response.setLeetcodeUsername(primaryCombination.getLeetcodeUsername());
        response.setProfileName(primaryCombination.getProfileName());
        response.setGithubStats(githubStats);
        response.setLeetcodeStats(leetcodeStats);
        response.setAiInsights(aiInsights);

        log.info("Generated AI insights for primary combination: {} + {}",
                primaryCombination.getGithubUsername(), primaryCombination.getLeetcodeUsername());

        return response;
    }

    // ✅ ADDED: Update combination
    @Override
    @Transactional
    public UserProfile.ProfileCombination updateCombination(String userId, String combinationId,
                                                            String newProfileName, boolean makePrimary) {
        UserProfile userProfile = userProfileRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException("User profile not found"));

        // Find the combination to update
        UserProfile.ProfileCombination combinationToUpdate = userProfile.getAnalyzedCombinations().stream()
                .filter(c -> c.getCombinationId().equals(combinationId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Combination not found: " + combinationId));

        // Update profile name if provided
        if (newProfileName != null && !newProfileName.trim().isEmpty()) {
            combinationToUpdate.setProfileName(newProfileName);
            log.info("Updated profile name to: {}", newProfileName);
        }

        // Handle primary setting
        if (makePrimary && !combinationToUpdate.isPrimary()) {
            userProfile.getAnalyzedCombinations().forEach(c -> c.setPrimary(false));
            combinationToUpdate.setPrimary(true);
            log.info("Set combination {} as primary for user {}", combinationId, userId);
        }

        userProfileRepository.save(userProfile);
        log.info("Updated combination {} for user {}", combinationId, userId);

        return combinationToUpdate;
    }

    // ✅ ADDED: Delete combination
    @Override
    @Transactional
    public void deleteCombination(String userId, String combinationId) {
        UserProfile userProfile = userProfileRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException("User profile not found"));

        // Find the combination first to get the usernames and check if it exists
        UserProfile.ProfileCombination combinationToDelete = userProfile.getAnalyzedCombinations().stream()
                .filter(c -> c.getCombinationId().equals(combinationId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Combination not found: " + combinationId));

        boolean wasPrimary = combinationToDelete.isPrimary();

        // Remove the combination from user profile
        userProfile.getAnalyzedCombinations().removeIf(c -> c.getCombinationId().equals(combinationId));

        // Handle primary assignment if we deleted the primary
        if (wasPrimary && !userProfile.getAnalyzedCombinations().isEmpty()) {
            userProfile.getAnalyzedCombinations().get(0).setPrimary(true);
            log.info("Auto-set first combination as primary after deletion");
        }

        userProfileRepository.save(userProfile);

        // Clean up orphaned profiles (optional - you can remove this if you want to keep data)
        cleanupOrphanedProfiles(userId, combinationToDelete);

        log.info("Deleted combination {} for user {}", combinationId, userId);
    }

    // ✅ ADDED: Get combination by ID
    @Override
    public UserProfile.ProfileCombination getCombinationById(String userId, String combinationId) {
        UserProfile userProfile = userProfileRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException("User profile not found"));

        return userProfile.getAnalyzedCombinations().stream()
                .filter(c -> c.getCombinationId().equals(combinationId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Combination not found: " + combinationId));
    }

    // ✅ ADDED: Cleanup orphaned profiles
    private void cleanupOrphanedProfiles(String userId, UserProfile.ProfileCombination deletedCombination) {
        // Check if GitHub username is used in any other combination
        boolean githubStillUsed = userProfileRepository.findById(userId)
                .map(userProfile -> userProfile.getAnalyzedCombinations().stream()
                        .anyMatch(c -> c.getGithubUsername().equals(deletedCombination.getGithubUsername())))
                .orElse(false);

        // Check if LeetCode username is used in any other combination
        boolean leetcodeStillUsed = userProfileRepository.findById(userId)
                .map(userProfile -> userProfile.getAnalyzedCombinations().stream()
                        .anyMatch(c -> c.getLeetcodeUsername().equals(deletedCombination.getLeetcodeUsername())))
                .orElse(false);

        // Delete orphaned profiles (not used in any other combination)
        if (!githubStillUsed) {
            try {
                githubProfileRepository.deleteByUserIdAndGithubUsername(
                        userId, deletedCombination.getGithubUsername());
                log.info("Deleted orphaned GitHub profile: {}", deletedCombination.getGithubUsername());
            } catch (Exception e) {
                log.warn("Failed to delete GitHub profile {}: {}", deletedCombination.getGithubUsername(), e.getMessage());
            }
        }

        // Note: LeetCode profile deletion would require similar repository method
        if (!leetcodeStillUsed) {
            log.info("LeetCode profile {} is orphaned (can be deleted)", deletedCombination.getLeetcodeUsername());
            // leetcodeProfileRepository.deleteByUserIdAndLeetcodeUsername(userId, deletedCombination.getLeetcodeUsername());
        }
    }

    private GithubRawStatsResponse mapToGithubRawStats(GithubProfile profile) {
        GithubRawStatsResponse response = new GithubRawStatsResponse();
        response.setGithubUsername(profile.getGithubUsername());
        response.setPublicRepoCount(profile.getPublicRepoCount());
        response.setFollowerCount(profile.getFollowerCount());
        response.setTotalStars(profile.getTotalStars());
        response.setLastYearCommits(profile.getLastYearCommits());
        response.setPrimaryLanguage(profile.getPrimaryLanguage());
        response.setPrimaryLanguagePct(profile.getPrimaryLanguagePct());
        return response;
    }

    private String generateAiInsights(GithubRawStatsResponse github, LeetcodeProfileDto leetcode) {
        // Your existing AI insights generation logic
        return String.format(
                "Based on your primary GitHub profile with %d repositories and %d followers, " +
                        "combined with your LeetCode performance (%d problems solved), " +
                        "you show strong skills in %s development.",
                github.getPublicRepoCount(),
                github.getFollowerCount(),
                leetcode.getProblemStats().getTotalSolved(),
                github.getPrimaryLanguage()
        );
    }
    @Override
    public Optional<UserProfile.ProfileCombination> getPrimaryCombo(String userId) {
        return userProfileRepository.findById(userId)
                .map(UserProfile::getAnalyzedCombinations)
                .orElse(List.of())
                .stream()
                .filter(UserProfile.ProfileCombination::isPrimary)
                .findFirst();
    }

}