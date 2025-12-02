package com.coderprofile.codeprofile_backend.service;

import com.coderprofile.codeprofile_backend.DTO.LeetcodeProfileDto;
import com.coderprofile.codeprofile_backend.models.LeetcodeRating;

import java.util.List;

public interface LeetcodeProfileService {
    // ✅ KEEP existing method for backward compatibility
    LeetcodeProfileDto getLeetcodeProfile(String userId);

    // ✅ ADD THIS METHOD - get specific profile by username
    LeetcodeProfileDto getLeetcodeProfile(String userId, String leetcodeUsername);

    // ✅ ADD: Get all LeetCode profiles
    List<LeetcodeProfileDto> getAllLeetcodeProfiles(String userId);

    LeetcodeRating getLeetcodeRating(String userId);

    // ✅ ADD: Get rating by specific username
    LeetcodeRating getLeetcodeRating(String userId, String leetcodeUsername);

    void fetchAndSaveLeetcodeProfile(String userId, String leetcodeUsername);

    // ✅ ADD: Delete specific profile
    void deleteLeetcodeProfile(String userId, String leetcodeUsername);
}