package com.coderprofile.codeprofile_backend.controllers;

import com.coderprofile.codeprofile_backend.DTO.LeetcodeProfileDto;
import com.coderprofile.codeprofile_backend.service.LeetcodeProfileService;
import com.coderprofile.codeprofile_backend.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/leetcode")
@RequiredArgsConstructor
public class LeetcodeFetchController {

    private final LeetcodeProfileService leetcodeProfileService;

    /**
     * ✅ POST /api/leetcode/fetch?username=abhinavbhope_lc
     * Fetches the latest LeetCode profile data for a username and saves it to DB.
     */
    @PostMapping("/fetch")
    public ResponseEntity<?> fetch(@RequestParam String username) {
        String userId = getAuthenticatedUserId();
        if (userId == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

        try {
            leetcodeProfileService.fetchAndSaveLeetcodeProfile(userId, username);
            return ResponseEntity.accepted().body("LeetCode profile fetched successfully for " + username);
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to fetch profile");
        }
    }

    /**
     * ✅ GET /api/leetcode/profile
     * Returns the first linked LeetCode profile (backward compatibility).
     */
    @GetMapping("/profile")
    public ResponseEntity<?> getProfile() {
        String userId = getAuthenticatedUserId();
        if (userId == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

        try {
            LeetcodeProfileDto profile = leetcodeProfileService.getLeetcodeProfile(userId);
            return ResponseEntity.ok(profile);
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        }
    }

    /**
     * ✅ GET /api/leetcode/profile/{leetcodeUsername}
     * Returns a specific profile by LeetCode username.
     */
    @GetMapping("/profile/{leetcodeUsername}")
    public ResponseEntity<?> getProfileByUsername(@PathVariable String leetcodeUsername) {
        String userId = getAuthenticatedUserId();
        if (userId == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

        try {
            LeetcodeProfileDto profile = leetcodeProfileService.getLeetcodeProfile(userId, leetcodeUsername);
            return ResponseEntity.ok(profile);
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        }
    }

    /**
     * ✅ GET /api/leetcode/profiles
     * Returns all LeetCode profiles linked to this user.
     */
    @GetMapping("/profiles")
    public ResponseEntity<?> getAllProfiles() {
        String userId = getAuthenticatedUserId();
        if (userId == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

        try {
            List<LeetcodeProfileDto> profiles = leetcodeProfileService.getAllLeetcodeProfiles(userId);
            return ResponseEntity.ok(profiles);
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        }
    }

    /**
     * ✅ DELETE /api/leetcode/profile/{leetcodeUsername}
     * Deletes a specific LeetCode profile (and rating) for the user.
     */
    @DeleteMapping("/profile/{leetcodeUsername}")
    public ResponseEntity<?> deleteProfile(@PathVariable String leetcodeUsername) {
        String userId = getAuthenticatedUserId();
        if (userId == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

        try {
            leetcodeProfileService.deleteLeetcodeProfile(userId, leetcodeUsername);
            return ResponseEntity.ok("Profile deleted successfully for username: " + leetcodeUsername);
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        }
    }

    /**
     * ✅ Helper method to extract authenticated userId from JWT
     */
    private String getAuthenticatedUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) return null;
        Object principal = authentication.getPrincipal();

        if (principal instanceof JwtAuthenticationFilter.AuthUser authUser) {
            return authUser.id();
        }
        return null;
    }
}
