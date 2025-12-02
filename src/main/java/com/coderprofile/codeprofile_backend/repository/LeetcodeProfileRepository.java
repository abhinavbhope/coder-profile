package com.coderprofile.codeprofile_backend.repository;

import com.coderprofile.codeprofile_backend.models.LeetcodeProfile;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.Update;
import java.util.List;
import java.util.Optional;

public interface LeetcodeProfileRepository extends MongoRepository<LeetcodeProfile, String> {

    // 🔹 Find any profile by userId (legacy support)
    Optional<LeetcodeProfile> findByUserId(String userId);

    // 🔹 Find profile by userId + LeetCode username
    Optional<LeetcodeProfile> findByUserIdAndLeetcodeUsername(String userId, String leetcodeUsername);

    // 🔹 Find all profiles for a user
    List<LeetcodeProfile> findAllByUserId(String userId);

    // 🔹 Count total profiles
    long countByUserId(String userId);

    // 🔹 Delete specific profile
    void deleteByUserIdAndLeetcodeUsername(String userId, String leetcodeUsername);

    // 🔹 Find primary LeetCode profile (for enrichment)
    Optional<LeetcodeProfile> findByUserIdAndIsPrimaryTrue(String userId);

    // 🔹 Unset all primary flags (when switching primary)
    @Query("{ 'userId': ?0, 'isPrimary': true }")
    @Update("{ '$set': { 'isPrimary': false } }")
    void unsetAllPrimaryByUserId(String userId);
    Optional<LeetcodeProfile> findByLeetcodeUsername(String leetcodeUsername);

}
