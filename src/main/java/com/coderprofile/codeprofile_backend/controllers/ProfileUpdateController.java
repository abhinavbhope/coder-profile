package com.coderprofile.codeprofile_backend.controllers;

import com.coderprofile.codeprofile_backend.security.JwtAuthenticationFilter;
import com.coderprofile.codeprofile_backend.service.GithubFetchService;
import com.coderprofile.codeprofile_backend.service.LeetcodeProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

// ProfileUpdateController.java
@RestController
@RequestMapping("/api/profiles")
@RequiredArgsConstructor
public class ProfileUpdateController {

    private final GithubFetchService githubFetchService;
    private final LeetcodeProfileService leetcodeProfileService;

    @PutMapping("/update-github")
    public ResponseEntity<Map<String, String>> updateGithubProfile(
            @AuthenticationPrincipal JwtAuthenticationFilter.AuthUser authUser,
            @RequestParam String newGithubUsername) {

        if (authUser == null) return ResponseEntity.status(401).build();

        try {
            // This will work because we're updating existing profile
            githubFetchService.fetchAndSave(newGithubUsername, authUser.id());
            return ResponseEntity.ok(Map.of("message", "GitHub profile updated successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/update-leetcode")
    public ResponseEntity<Map<String, String>> updateLeetcodeProfile(
            @AuthenticationPrincipal JwtAuthenticationFilter.AuthUser authUser,
            @RequestParam String newLeetcodeUsername) {

        if (authUser == null) return ResponseEntity.status(401).build();

        try {
            leetcodeProfileService.fetchAndSaveLeetcodeProfile(authUser.id(), newLeetcodeUsername);
            return ResponseEntity.ok(Map.of("message", "LeetCode profile updated successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

}