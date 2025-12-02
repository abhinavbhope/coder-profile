package com.coderprofile.codeprofile_backend.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class EnrichStatusResponse {
    private boolean enriched;           // Overall enrichment status
    private boolean githubEnriched;     // GitHub-specific status
    private boolean leetcodeEnriched;   // LeetCode-specific status
    private String userId;              // User ID for reference
    private String combinationId;       // Combination ID
    private String error;               // Error message if any

    // ✅ Constructor for success case - FIXED: Added combinationId parameter
    public EnrichStatusResponse(boolean enriched, boolean githubEnriched,
                                boolean leetcodeEnriched, String userId, String combinationId) {
        this.enriched = enriched;
        this.githubEnriched = githubEnriched;
        this.leetcodeEnriched = leetcodeEnriched;
        this.userId = userId;
        this.combinationId = combinationId;
    }

    // ✅ Constructor for error case
    public EnrichStatusResponse(String error) {
        this.error = error;
    }
}