package com.coderprofile.codeprofile_backend.repository;


import com.coderprofile.codeprofile_backend.models.LeetcodeRating;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface LeetcodeRatingRepository extends MongoRepository<LeetcodeRating, String> {
    Optional<LeetcodeRating> findByUserId(String userId);
    Optional<LeetcodeRating> findByUserIdAndLeetcodeUsername(String userId, String leetcodeUsername);
}
