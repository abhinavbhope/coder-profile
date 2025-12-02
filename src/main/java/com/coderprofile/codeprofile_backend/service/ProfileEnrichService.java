package com.coderprofile.codeprofile_backend.service;

import com.coderprofile.codeprofile_backend.ai.GeminiService;
import com.coderprofile.codeprofile_backend.DTO.*;
import com.coderprofile.codeprofile_backend.ai.OpenRouterService;
import com.coderprofile.codeprofile_backend.mappers.ProfileDataMapper;
import com.coderprofile.codeprofile_backend.models.GithubProfile;
import com.coderprofile.codeprofile_backend.models.LeetcodeProfile;
import com.coderprofile.codeprofile_backend.models.LeetcodeRating;
import com.coderprofile.codeprofile_backend.models.RepositoryStructure;
import com.coderprofile.codeprofile_backend.repository.GithubProfileRepository;
import com.coderprofile.codeprofile_backend.repository.LeetcodeProfileRepository;
import com.coderprofile.codeprofile_backend.repository.LeetcodeRatingRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileEnrichService {

    private final GithubProfileRepository githubRepo;
    private final LeetcodeProfileRepository leetcodeRepo;
    private final LeetcodeRatingRepository ratingRepo;
    private final OpenRouterService openRouterService;
    private final ProfileDataMapper profileDataMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public void enrich(ProfileEnrichRequest req) {
        String userId = req.getUserId();
        String githubUsername = req.getGithubUsername();
        String leetcodeUsername = req.getLeetcodeUsername();

        GithubProfile gh = githubRepo.findByUserIdAndGithubUsername(userId, githubUsername)
                .orElseThrow(() -> new IllegalStateException("GitHub profile not found"));
        if (!gh.isPrimary()) {
            gh.setPrimary(true);
            gh.setProfileName(req.getProfileName());
            githubRepo.save(gh); // Save immediately
            log.info("🔄 Auto-corrected GitHub profile primary status for: {}", githubUsername);
        }
        LeetcodeProfile lc = leetcodeRepo.findByUserIdAndLeetcodeUsername(userId, leetcodeUsername)
                .orElseThrow(() -> new IllegalStateException("LeetCode profile not found"));

        GithubProfileDto githubDto = profileDataMapper.mapToGithubProfileDto(gh);
        LeetcodeProfileDto leetcodeDto = profileDataMapper.mapToLeetcodeProfileDto(lc);

        List<RepoDto> reposToAnalyze = githubDto.getRepos() != null ?
                githubDto.getRepos().stream().limit(10).collect(Collectors.toList()) :
                List.of();

        logRepositoryStructureDebug(reposToAnalyze);

        String prompt = buildPrompt(githubDto, leetcodeDto, reposToAnalyze);
        log.debug("=== PROMPT SENT TO GEMINI ===\n{}\n============================", prompt);

        String reply = openRouterService.generateText(prompt);
        log.debug("=== GEMINI RAW RESPONSE ===\n{}\n============================", reply);

        applyGithubEnrichment(gh, reply);
        githubRepo.save(gh);
        applyLeetcodeEnrichment(userId, leetcodeUsername, reply);

        log.info("✅ Enrichment completed for user {}", userId);
    }

    private String buildPrompt(GithubProfileDto gh, LeetcodeProfileDto lc, List<RepoDto> repos) {
        StringBuilder prompt = new StringBuilder();

        prompt.append("""
    You are an expert software architect and technical interviewer analyzing developer profiles.
    Your task is to provide ACCURATE, DETAILED analysis of repository structure and code quality.
    
    CRITICAL INSTRUCTIONS:
    1. Analyze the ACTUAL repository structure data provided
    2. Give REALISTIC scores based on industry standards
    3. Focus on STRUCTURAL QUALITY, not just presence/absence of files
    4. Provide SPECIFIC, ACTIONABLE feedback
    
    SCORING GUIDELINES (0-100 scale):
    - 90-100: Production-ready, excellent structure, comprehensive testing
    - 80-89: Very good structure, follows best practices, some tests
    - 70-79: Good structure, follows patterns, basic organization
    - 60-69: Acceptable structure, some organization, limited testing
    - 50-59: Basic structure, needs improvement
    - Below 50: Poor structure or incomplete
    
    """);

        // --- GitHub Profile Context ---
        prompt.append("### DEVELOPER CONTEXT ###\n");
        prompt.append("GitHub Username: ").append(gh.getGithubUsername()).append("\n");
        prompt.append("Primary Language: ").append(gh.getPrimaryLanguage()).append("\n");
        prompt.append("Public Repositories: ").append(gh.getPublicRepoCount()).append("\n");
        prompt.append("Followers: ").append(gh.getFollowerCount()).append("\n\n");

        // --- Repository Analysis Section ---
        prompt.append("### REPOSITORY STRUCTURE ANALYSIS ###\n");
        prompt.append("Analyze EACH repository below based on ACTUAL structure data:\n\n");

        for (RepoDto repo : repos) {
            prompt.append("--- Repository: ").append(repo.getRepoName()).append(" ---\n");
            prompt.append("Primary Language: ").append(repo.getPrimaryLanguage()).append("\n");
            prompt.append("Stars: ").append(repo.getStarCount()).append(" | Forks: ").append(repo.getForkCount()).append("\n");
            prompt.append("Features: Readme=").append(repo.getHasReadme())
                    .append(", Tests=").append(repo.getHasTests())
                    .append(", Docker=").append(repo.getHasDockerfile())
                    .append(", CI=").append(repo.getHasCi()).append("\n");

            // Detailed structure analysis
            if (repo.getRepositoryStructure() != null) {
                RepositoryStructure structure = repo.getRepositoryStructure();
                prompt.append("STRUCTURE ANALYSIS:\n");
                prompt.append("- Source Directories: ").append(structure.getSourceDirectories().size()).append("\n");
                prompt.append("- Test Directories: ").append(structure.getTestDirectories().size()).append("\n");
                prompt.append("- Config Files: ").append(structure.getConfigFiles().size()).append("\n");
                prompt.append("- Documentation Files: ").append(structure.getDocumentationFiles().size()).append("\n");
                prompt.append("- Build Files: ").append(structure.getBuildFiles().size()).append("\n");
                prompt.append("- Total Files: ").append(structure.getTotalFiles()).append("\n");
                prompt.append("- Architecture: ").append(structure.getPrimaryArchitecture()).append("\n");
                prompt.append("- Structure Quality Score: ").append(structure.getStructureQualityScore()).append("/100\n");

                // Show key directories for context
                if (!structure.getSourceDirectories().isEmpty()) {
                    prompt.append("- Key Source Dirs: ").append(structure.getSourceDirectories().stream()
                            .limit(5).collect(Collectors.joining(", "))).append("\n");
                }
                if (!structure.getTestDirectories().isEmpty()) {
                    prompt.append("- Test Dirs: ").append(structure.getTestDirectories().stream()
                            .limit(3).collect(Collectors.joining(", "))).append("\n");
                }
            } else {
                prompt.append("STRUCTURE: No structure data available\n");
            }
            prompt.append("\n");
        }

        // --- LeetCode Context ---
        prompt.append("### LEETCODE PROFILE ###\n");
        prompt.append("Username: ").append(lc.getLeetcodeUsername()).append("\n");
        if (lc.getProblemStats() != null) {
            prompt.append("Problems Solved: ").append(lc.getProblemStats().getTotalSolved()).append("\n");
            prompt.append("Breakdown: Easy=").append(lc.getProblemStats().getEasySolved())
                    .append(", Medium=").append(lc.getProblemStats().getMediumSolved())
                    .append(", Hard=").append(lc.getProblemStats().getHardSolved()).append("\n\n");
        }

        // --- Analysis Task ---
        prompt.append("""
    ### ANALYSIS TASK ###
    
    For EACH repository, provide DETAILED analysis:
    {
      "repoName": "exact_name_match",
      "qualityScore": REALISTIC_SCORE,  // Based on actual structure quality
      "architectureScore": REALISTIC_SCORE,  // Architecture soundness
      "testingSetupScore": REALISTIC_SCORE,  // Testing infrastructure quality
      "codeOrganizationScore": REALISTIC_SCORE,  // File/folder organization
      "qualityReason": "SPECIFIC, DETAILED analysis of what's good and what needs improvement",
      "detectedPatterns": ["ACTUAL_PATTERNS_FOUND"]
    }
    
    Provide OVERALL GitHub assessment:
    {
      "overallScore": REALISTIC_OVERALL_SCORE,
      "skillLevel": "BEGINNER|INTERMEDIATE|ADVANCED|EXPERT",
      "strengths": ["SPECIFIC_STRENGTHS"],
      "improvementAreas": ["SPECIFIC_AREAS_FOR_IMPROVEMENT"]
    }
    
    Provide OVERALL LeetCode assessment:
    {
      "overallScore": REALISTIC_SCORE,
      "problemSolvingScore": REALISTIC_SCORE,
      "algorithmScore": REALISTIC_SCORE, 
      "dataStructureScore": REALISTIC_SCORE,
      "contestPerformanceScore": REALISTIC_SCORE,
      "skillLevel": "BEGINNER|INTERMEDIATE|ADVANCED|EXPERT",
      "primarySpecialization": "REALISTIC_SPECIALIZATION",
      "strengths": ["SPECIFIC_STRENGTHS"],
      "improvementAreas": ["SPECIFIC_WEAKNESSES"],
      "recommendedTopics": ["RELEVANT_TOPICS"],
      "detailedAnalysis": "COMPREHENSIVE_ANALYSIS"
    }
    
    Return EXACT JSON format:
    {
      "repositories": [...],
      "githubOverall": {...},
      "leetcodeOverall": {...}
    }
    
    IMPORTANT: Be REALISTIC and SPECIFIC in your analysis and scoring!
    """);

        return prompt.toString();
    }

    private String structureSummary(RepositoryStructure structure) {
        if (structure == null) return "No structure data available.";
        return String.format(
                "Dirs: %s, Tests: %s, Configs: %s, Docs: %s, Build: %s, PrimaryArch: %s, TotalFiles: %d",
                structure.getSourceDirectories(),
                structure.getTestDirectories(),
                structure.getConfigFiles(),
                structure.getDocumentationFiles(),
                structure.getBuildFiles(),
                structure.getPrimaryArchitecture(),
                structure.getTotalFiles()
        );
    }

    private void logRepositoryStructureDebug(List<RepoDto> reposToAnalyze) {
        log.info("🔍 Analyzing {} repositories...", reposToAnalyze.size());
        for (RepoDto repo : reposToAnalyze) {
            log.info("\n=== 📁 Repository: {} ===", repo.getRepoName());
            if (repo.getRepositoryStructure() != null) {
                var structure = repo.getRepositoryStructure();
                log.info("Language: {}", repo.getPrimaryLanguage());
                log.info("Total Files: {} | Total Folders: {}", structure.getTotalFiles(), structure.getTotalFolders());
                log.info("Primary Architecture: {}", structure.getPrimaryArchitecture());
                log.info("Structure Quality Score: {}", structure.getStructureQualityScore());

                if (structure.getSourceDirectories() != null && !structure.getSourceDirectories().isEmpty()) {
                    log.info("🧩 Source Files:");
                    structure.getSourceDirectories().forEach(file -> log.info("   - {}", file));
                }
                if (structure.getTestDirectories() != null && !structure.getTestDirectories().isEmpty()) {
                    log.info("🧪 Test Files:");
                    structure.getTestDirectories().forEach(file -> log.info("   - {}", file));
                }
            } else {
                log.warn("⚠️ No structure data found for {}", repo.getRepoName());
            }
        }
    }

    /* ---------- FIXED: Proper JSON parsing for AI response ---------- */
    private void applyGithubEnrichment(GithubProfile gh, String reply) {
        try {
            String cleanReply = validateAndFixJson(reply);
            Map<String, Object> responseMap = parseJsonResponse(cleanReply);

            // ✅ Extract OVERALL GitHub scores from AI
            Map<String, Object> githubOverall = (Map<String, Object>) responseMap.get("githubOverall");
            if (githubOverall != null) {
                gh.setDerivedScore(extractIntegerValue(githubOverall, "overallScore"));
                gh.setDerivedLevel(extractStringValue(githubOverall, "skillLevel"));
                gh.setScoreCalculatedAt(LocalDateTime.now());

                log.info("✅ AI determined GitHub overall score: {}, level: {}",
                        gh.getDerivedScore(), gh.getDerivedLevel());
            } else {
                log.warn("⚠️ No overall GitHub assessment found in AI response");
            }

            // ✅ Process individual repository analyses
            List<Map<String, Object>> repoAnalyses = (List<Map<String, Object>>) responseMap.get("repositories");
            if (repoAnalyses != null && !repoAnalyses.isEmpty()) {
                applyRepositoryEnrichments(gh, repoAnalyses);
            } else {
                log.warn("⚠️ No repository analyses found in AI response");
            }

        } catch (Exception e) {
            log.error("❌ Failed to apply GitHub enrichment: {}", e.getMessage(), e);
            applyFallbackGithubEnrichment(gh);
        }
    }

    private void applyRepositoryEnrichments(GithubProfile gh, List<Map<String, Object>> repoAnalyses) {
        Map<String, Map<String, Object>> analysisMap = repoAnalyses.stream()
                .collect(Collectors.toMap(
                        analysis -> (String) analysis.get("repoName"),
                        analysis -> analysis
                ));

        List<GithubProfile.RepoPrompt> reposToProcess = gh.getRepos() != null ?
                gh.getRepos().stream().limit(10).collect(Collectors.toList()) :
                List.of();

        int processedCount = 0;
        for (GithubProfile.RepoPrompt repo : reposToProcess) {
            Map<String, Object> analysis = analysisMap.get(repo.getRepoName());

            if (analysis != null) {
                // ✅ Let AI determine all scores
                repo.setQualityScore(extractIntegerValue(analysis, "qualityScore"));
                repo.setArchitectureScore(extractDoubleValue(analysis, "architectureScore"));
                repo.setTestingSetupScore(extractDoubleValue(analysis, "testingSetupScore"));
                repo.setQualityReason(extractStringValue(analysis, "qualityReason"));

                @SuppressWarnings("unchecked")
                List<String> patterns = (List<String>) analysis.get("detectedPatterns");
                repo.setDetectedPatterns(patterns);

                log.info("✅ AI enriched repo {}: Quality={}, Architecture={}, Testing={}",
                        repo.getRepoName(), repo.getQualityScore(),
                        repo.getArchitectureScore(), repo.getTestingSetupScore());
                processedCount++;
            } else {
                log.warn("⚠️ No AI analysis found for repo: {}", repo.getRepoName());
            }
        }

        log.info("📊 AI successfully analyzed {}/{} repositories",
                processedCount, reposToProcess.size());
    }

    private void applyLeetcodeEnrichment(String userId, String username, String reply) {
        try {
            String cleanReply = validateAndFixJson(reply);
            Map<String, Object> responseMap = parseJsonResponse(cleanReply);

            // ✅ Extract LeetCode overall assessment from AI
            Map<String, Object> leetcodeOverall = (Map<String, Object>) responseMap.get("leetcodeOverall");
            if (leetcodeOverall != null) {
                LeetcodeRating rating = ratingRepo.findByUserId(userId).orElse(new LeetcodeRating());
                rating.setUserId(userId);
                rating.setLeetcodeUsername(username);
                rating.setOverallScore(extractDoubleValue(leetcodeOverall, "overallScore"));
                rating.setProblemSolvingScore(extractDoubleValue(leetcodeOverall, "problemSolvingScore"));
                rating.setAlgorithmScore(extractDoubleValue(leetcodeOverall, "algorithmScore"));
                rating.setDataStructureScore(extractDoubleValue(leetcodeOverall, "dataStructureScore"));
                rating.setContestPerformanceScore(extractDoubleValue(leetcodeOverall, "contestPerformanceScore"));
                rating.setSkillLevel(extractStringValue(leetcodeOverall, "skillLevel"));
                rating.setPrimarySpecialization(extractStringValue(leetcodeOverall, "primarySpecialization"));
                rating.setStrengths(extractListValue(leetcodeOverall, "strengths"));
                rating.setImprovementAreas(extractListValue(leetcodeOverall, "improvementAreas"));
                rating.setRecommendedTopics(extractListValue(leetcodeOverall, "recommendedTopics"));
                rating.setDetailedAnalysis(extractStringValue(leetcodeOverall, "detailedAnalysis"));
                rating.setCalculatedAt(LocalDateTime.now());
                ratingRepo.save(rating);

                log.info("✅ AI determined LeetCode overall score: {}, level: {}",
                        rating.getOverallScore(), rating.getSkillLevel());
            } else {
                log.warn("⚠️ No overall LeetCode assessment found in AI response");
            }

        } catch (Exception e) {
            log.error("❌ Failed to apply LeetCode enrichment: {}", e.getMessage(), e);
            applyFallbackLeetcodeEnrichment(userId, username);
        }
    }

    /* ---------- EXISTING HELPER METHODS (keep these) ---------- */
    private String validateAndFixJson(String reply) {
        if (reply == null || reply.trim().isEmpty()) {
            log.warn("Empty response from Gemini, returning empty JSON");
            return "{}";
        }
        String cleanReply = reply.replace("```json", "").replace("```", "").trim();
        try {
            objectMapper.readTree(cleanReply);
            log.info("✅ JSON response is valid");
            return cleanReply;
        } catch (Exception e) {
            log.warn("⚠️ JSON response is invalid, attempting to fix: {}", e.getMessage());
            return fixIncompleteJson(cleanReply);
        }
    }

    private String fixIncompleteJson(String text) {
        int lastCompleteBrace = text.lastIndexOf('}');
        if (lastCompleteBrace != -1) {
            int braceCount = 1;
            for (int i = lastCompleteBrace - 1; i >= 0; i--) {
                if (text.charAt(i) == '}') braceCount++;
                if (text.charAt(i) == '{') braceCount--;
                if (braceCount == 0) {
                    String fixedJson = text.substring(0, lastCompleteBrace + 1);
                    log.info("✅ Fixed incomplete JSON, new length: {}", fixedJson.length());
                    return fixedJson;
                }
            }
        }
        log.warn("❌ Could not fix JSON, returning empty object");
        return "{}";
    }

    private Map<String, Object> parseJsonResponse(String jsonText) {
        try {
            return objectMapper.readValue(jsonText, new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            log.error("❌ Failed to parse JSON response: {}", e.getMessage());
            return new HashMap<>();
        }
    }

    private Integer extractIntegerValue(Map<String, Object> map, String key) {
        try {
            Object value = map.get(key);
            if (value instanceof Number) return ((Number) value).intValue();
            if (value instanceof String) {
                try {
                    return Integer.parseInt((String) value);
                } catch (NumberFormatException e) {
                    return null;
                }
            }
            return null;
        } catch (Exception e) {
            log.debug("❌ Failed to extract integer for key '{}': {}", key, e.getMessage());
            return null;
        }
    }

    private Double extractDoubleValue(Map<String, Object> map, String key) {
        try {
            Object value = map.get(key);
            if (value instanceof Number) return ((Number) value).doubleValue();
            if (value instanceof String) {
                try {
                    return Double.parseDouble((String) value);
                } catch (NumberFormatException e) {
                    return null;
                }
            }
            return null;
        } catch (Exception e) {
            log.debug("❌ Failed to extract double for key '{}': {}", key, e.getMessage());
            return null;
        }
    }

    private String extractStringValue(Map<String, Object> map, String key) {
        try {
            Object value = map.get(key);
            if (value instanceof String) return (String) value;
            if (value != null) return value.toString();
            return "N/A";
        } catch (Exception e) {
            log.debug("❌ Failed to extract string for key '{}': {}", key, e.getMessage());
            return "N/A";
        }
    }

    @SuppressWarnings("unchecked")
    private List<String> extractListValue(Map<String, Object> map, String key) {
        try {
            Object value = map.get(key);
            if (value instanceof List) {
                return ((List<Object>) value).stream()
                        .map(Object::toString)
                        .collect(Collectors.toList());
            }
            return List.of();
        } catch (Exception e) {
            log.debug("❌ Failed to extract list for key '{}': {}", key, e.getMessage());
            return List.of();
        }
    }

    private void applyFallbackGithubEnrichment(GithubProfile gh) {
        gh.setScoreCalculatedAt(LocalDateTime.now());
        log.warn("⚠️ GitHub enrichment failed - no AI scores applied");
    }

    private void applyFallbackLeetcodeEnrichment(String userId, String username) {
        log.warn("⚠️ LeetCode enrichment failed - no AI rating created for user: {}", username);
    }
}