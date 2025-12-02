package com.coderprofile.codeprofile_backend.repository;

import com.coderprofile.codeprofile_backend.models.GithubProfile;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import java.util.List;
import java.util.Optional;

public interface GithubProfileRepository extends MongoRepository<GithubProfile, String> {

    // 🔹 Get all GitHub profiles linked to a user
    List<GithubProfile> findAllByUserId(String userId);

    // 🔹 Find GitHub profile by userId + GitHub username
    Optional<GithubProfile> findByUserIdAndGithubUsername(String userId, String githubUsername);

    // 🔹 Find primary GitHub profile (single) - KEEP THIS ONE
    Optional<GithubProfile> findByUserIdAndIsPrimaryTrue(String userId);

    // 🔹 Find ALL primary profiles for a user - USE DIFFERENT NAME
    List<GithubProfile> findAllByUserIdAndIsPrimaryTrue(String userId);

    // 🔹 Find by profileName (optional alias)
    Optional<GithubProfile> findByUserIdAndProfileName(String userId, String profileName);

    // 🔹 Count total profiles for user
    long countByUserId(String userId);

    // 🔹 Delete by userId + GitHub username
    void deleteByUserIdAndGithubUsername(String userId, String githubUsername);

    // 🔹 Unset all primary profiles for a user - FIXED
    default int unsetAllPrimaryByUserId(String userId) {
        List<GithubProfile> primaryProfiles = findAllByUserIdAndIsPrimaryTrue(userId);
        if (primaryProfiles.isEmpty()) {
            return 0;
        }

        primaryProfiles.forEach(profile -> profile.setPrimary(false));
        saveAll(primaryProfiles);

        return primaryProfiles.size();
    }

    Optional<GithubProfile> findByGithubUsername(String githubUsername);
}