package com.coderprofile.codeprofile_backend.controllers;

import com.coderprofile.codeprofile_backend.DTO.EnrichStatusResponse;
import com.coderprofile.codeprofile_backend.models.GithubProfile;
import com.coderprofile.codeprofile_backend.models.LeetcodeRating;
import com.coderprofile.codeprofile_backend.models.UserProfile;
import com.coderprofile.codeprofile_backend.repository.GithubProfileRepository;
import com.coderprofile.codeprofile_backend.repository.LeetcodeRatingRepository;
import com.coderprofile.codeprofile_backend.security.JwtAuthenticationFilter;
import com.coderprofile.codeprofile_backend.service.ProfileCombinationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@Slf4j
@RestController
@RequiredArgsConstructor
public class ProfileEnrichedController {

    private final GithubProfileRepository githubRepo;
    private final LeetcodeRatingRepository leetcodeRatingRepo;
    private final ProfileCombinationService comboService; // Add this

    @GetMapping("/api/status")
    public ResponseEntity<EnrichStatusResponse> getEnrichmentStatus() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !authentication.isAuthenticated()) {
                return ResponseEntity.status(401).build();
            }

            JwtAuthenticationFilter.AuthUser authUser = (JwtAuthenticationFilter.AuthUser) authentication.getPrincipal();
            String userId = authUser.id();

            log.info("🔍 Checking enrichment status for user: {}", userId);

            // ✅ FIX: Get the CURRENT primary combination
            Optional<UserProfile.ProfileCombination> primaryCombo = comboService.getPrimaryCombo(userId);

            boolean githubEnriched = false;
            boolean leetcodeEnriched = false;
            String combinationId = "none";

            if (primaryCombo.isPresent()) {
                UserProfile.ProfileCombination combo = primaryCombo.get();
                combinationId = combo.getCombinationId();

                log.info("🔍 Checking primary combination: {} (GitHub: {}, LeetCode: {})",
                        combo.getCombinationId(), combo.getGithubUsername(), combo.getLeetcodeUsername());

                // ✅ FIX: Check ONLY the primary GitHub profile
                Optional<GithubProfile> primaryGithub = githubRepo.findByUserIdAndGithubUsername(
                        userId, combo.getGithubUsername());
                githubEnriched = primaryGithub
                        .map(p -> p.getDerivedScore() != null)
                        .orElse(false);

                // ✅ FIX: Check LeetCode rating for the CURRENT primary username
                Optional<LeetcodeRating> leetcodeRating = leetcodeRatingRepo.findByUserIdAndLeetcodeUsername(
                        userId, combo.getLeetcodeUsername());
                leetcodeEnriched = leetcodeRating
                        .map(r -> r.getOverallScore() != null)
                        .orElse(false);

                log.info("🔍 Primary GitHub '{}' enriched: {}", combo.getGithubUsername(), githubEnriched);
                log.info("🔍 Primary LeetCode '{}' enriched: {}", combo.getLeetcodeUsername(), leetcodeEnriched);
            } else {
                log.warn("⚠️ No primary combination found for user: {}", userId);
            }

            boolean fullyEnriched = githubEnriched && leetcodeEnriched;

            EnrichStatusResponse response = new EnrichStatusResponse(
                    fullyEnriched, githubEnriched, leetcodeEnriched, userId, combinationId);

            log.info("🔄 /api/status - User: {}, Combo: {}, GitHub: {}, LeetCode: {}, Fully: {}",
                    userId, combinationId, githubEnriched, leetcodeEnriched, fullyEnriched);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ /api/status error: {}", e.getMessage(), e);
            return ResponseEntity.badRequest()
                    .body(new EnrichStatusResponse("Error checking enrichment: " + e.getMessage()));
        }
    }
}