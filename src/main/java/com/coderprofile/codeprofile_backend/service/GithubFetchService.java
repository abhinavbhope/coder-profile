package com.coderprofile.codeprofile_backend.service;

public interface GithubFetchService {
    /**
     * Fetches raw GitHub stats for the given username,
     * maps them to the entity, and saves it linked to userId.
     * Supports multi-profile system.
     */
    void fetchAndSave(String githubUsername, String userId, String profileName, boolean makePrimary);

    // ✅ Keep the old method for backward compatibility (calls new one)
    default void fetchAndSave(String githubUsername, String userId) {
        fetchAndSave(githubUsername, userId, githubUsername, false);
    }
}