package com.coderprofile.codeprofile_backend.controllers;

import com.coderprofile.codeprofile_backend.DTO.ProfileEnrichRequest;
import com.coderprofile.codeprofile_backend.models.UserProfile;
import com.coderprofile.codeprofile_backend.security.JwtAuthenticationFilter;
import com.coderprofile.codeprofile_backend.service.ProfileCombinationService;
import com.coderprofile.codeprofile_backend.service.ProfileEnrichProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
@RestController
@RequiredArgsConstructor
@Slf4j  // Add this
public class ProfileEnrichController {

    private final ProfileEnrichProducer profileEnrichProducer;
    private final ProfileCombinationService comboService;

    @PostMapping("/api/profiles/enrich")
    public ResponseEntity<Void> triggerEnrichment(@AuthenticationPrincipal JwtAuthenticationFilter.AuthUser authUser) {
        String userId = authUser.id();

        log.info("🎯 === ENRICHMENT TRIGGERED ===");
        log.info("🎯 User ID: {}", userId);

        UserProfile.ProfileCombination primary = comboService
                .getPrimaryCombo(userId)
                .orElseThrow(() -> {
                    log.error("❌ No primary combination found for user: {}", userId);
                    return new ResponseStatusException(
                            HttpStatus.CONFLICT, "Set a primary GitHub + LeetCode combination first");
                });

        // 🔥 CRITICAL DEBUG INFO
        log.info("🎯 PRIMARY COMBINATION FOUND:");
        log.info("🎯   Combination ID: {}", primary.getCombinationId());
        log.info("🎯   Profile Name: {}", primary.getProfileName());
        log.info("🎯   GitHub: {}", primary.getGithubUsername());
        log.info("🎯   LeetCode: {}", primary.getLeetcodeUsername());
        log.info("🎯   Is Primary: {}", primary.isPrimary());
        log.info("🎯   Analyzed At: {}", primary.getAnalyzedAt());

        ProfileEnrichRequest req = new ProfileEnrichRequest();
        req.setUserId(userId);
        req.setCombinationId(primary.getCombinationId());
        req.setGithubUsername(primary.getGithubUsername());
        req.setLeetcodeUsername(primary.getLeetcodeUsername());
        req.setProfileName(primary.getProfileName());
        req.setPrimary(primary.isPrimary());

        log.info("🎯 Sending to Kafka: combinationId={}", req.getCombinationId());

        profileEnrichProducer.send(req);

        log.info("🎯 === ENRICHMENT REQUEST SENT ===");
        return ResponseEntity.accepted().build();
    }
}