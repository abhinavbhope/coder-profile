package com.coderprofile.codeprofile_backend.controllers;

import com.coderprofile.codeprofile_backend.DTO.CombinedAnalysisRequest;
import com.coderprofile.codeprofile_backend.DTO.CombinedInsightsResponse;
import com.coderprofile.codeprofile_backend.DTO.UpdateCombinationRequest;
import com.coderprofile.codeprofile_backend.models.UserProfile;
import com.coderprofile.codeprofile_backend.security.JwtAuthenticationFilter;
import com.coderprofile.codeprofile_backend.service.ProfileCombinationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileAnalysisController {

    private final ProfileCombinationService combinationService;

    @PostMapping("/analyze")
    public ResponseEntity<?> analyzeProfile(@RequestBody CombinedAnalysisRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userId = ((JwtAuthenticationFilter.AuthUser) authentication.getPrincipal()).id();

        try {
            UserProfile.ProfileCombination combination = combinationService.addCombination(
                    userId,
                    request.getGithubUsername(),
                    request.getLeetcodeUsername(),
                    request.getProfileName(),
                    request.isMakePrimary()
            );
            log.info("✅ Successfully analyzed profile for user: {}", userId);
            return ResponseEntity.ok(combination);
        } catch (IllegalArgumentException e) {
            log.warn("❌ Invalid request for user {}: {}", userId, e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        } catch (IllegalStateException e) {
            log.warn("❌ Business rule violation for user {}: {}", userId, e.getMessage());
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        } catch (Exception e) {
            log.error("❌ Unexpected error for user {}: {}", userId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("An unexpected error occurred");
        }
    }

    @GetMapping("/combinations")
    public ResponseEntity<List<UserProfile.ProfileCombination>> getCombinations() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userId = ((JwtAuthenticationFilter.AuthUser) authentication.getPrincipal()).id();

        return ResponseEntity.ok(combinationService.getUserCombinations(userId));
    }

    // ✅ MAKE SURE THIS ENDPOINT IS CORRECTLY DEFINED
    @GetMapping("/combinations/{combinationId}")
    public ResponseEntity<UserProfile.ProfileCombination> getCombinationById(
            @PathVariable String combinationId) {

        log.info("🔄 Getting combination by ID: {}", combinationId);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userId = ((JwtAuthenticationFilter.AuthUser) authentication.getPrincipal()).id();

        try {
            UserProfile.ProfileCombination combination =
                    combinationService.getCombinationById(userId, combinationId);
            return ResponseEntity.ok(combination);
        } catch (IllegalStateException e) {
            log.error("❌ Combination not found: {}", combinationId);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @PutMapping("/combinations/{combinationId}")
    public ResponseEntity<UserProfile.ProfileCombination> updateCombination(
            @PathVariable String combinationId,
            @RequestBody UpdateCombinationRequest request) {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userId = ((JwtAuthenticationFilter.AuthUser) authentication.getPrincipal()).id();

        UserProfile.ProfileCombination updatedCombination = combinationService.updateCombination(
                userId, combinationId, request.getProfileName(), request.isMakePrimary());

        return ResponseEntity.ok(updatedCombination);
    }

    @DeleteMapping("/combinations/{combinationId}")
    public ResponseEntity<Void> deleteCombination(@PathVariable String combinationId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userId = ((JwtAuthenticationFilter.AuthUser) authentication.getPrincipal()).id();

        combinationService.deleteCombination(userId, combinationId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/combinations/{combinationId}/primary")
    public ResponseEntity<Void> setPrimaryCombination(@PathVariable String combinationId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userId = ((JwtAuthenticationFilter.AuthUser) authentication.getPrincipal()).id();

        combinationService.setPrimaryCombination(userId, combinationId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/insights/primary")
    public ResponseEntity<CombinedInsightsResponse> getPrimaryInsights() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userId = ((JwtAuthenticationFilter.AuthUser) authentication.getPrincipal()).id();

        CombinedInsightsResponse insights = combinationService.getPrimaryCombinationInsights(userId);
        return ResponseEntity.ok(insights);
    }
}