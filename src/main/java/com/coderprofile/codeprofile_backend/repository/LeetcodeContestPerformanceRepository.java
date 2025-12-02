// Add this method to your existing LeetcodeContestPerformanceRepository
package com.coderprofile.codeprofile_backend.repository;

import com.coderprofile.codeprofile_backend.models.LeetcodeContestPerformance;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface LeetcodeContestPerformanceRepository extends MongoRepository<LeetcodeContestPerformance, String> {
    List<LeetcodeContestPerformance> findByUserIdOrderByContestTimeDesc(String userId);
    List<LeetcodeContestPerformance> findByUserIdAndLeetcodeUsernameOrderByContestTimeDesc(String userId, String leetcodeUsername);
}