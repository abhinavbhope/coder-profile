package com.coderprofile.codeprofile_backend.serviceImpl;

import com.coderprofile.codeprofile_backend.DTO.*;
import com.coderprofile.codeprofile_backend.mappers.ProfileDataMapper;
import com.coderprofile.codeprofile_backend.models.*;
import com.coderprofile.codeprofile_backend.repository.*;
import com.coderprofile.codeprofile_backend.service.InDepthEnrichedProfileService;
import com.coderprofile.codeprofile_backend.service.ProfileCombinationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;


@Slf4j
@Service
@RequiredArgsConstructor
public class InDepthEnrichedProfileServiceImpl implements InDepthEnrichedProfileService {

    private final UserProfileRepository userProfileRepository;
    private final GithubProfileRepository githubProfileRepository;
    private final LeetcodeProfileRepository leetcodeProfileRepository;
    private final LeetcodeRatingRepository leetcodeRatingRepository;
    private final LeetcodeContestPerformanceRepository contestPerformanceRepository;
    private final ProfileCombinationService profileCombinationService;
    private final ProfileDataMapper profileDataMapper;

    @Override
    public InDepthEnrichedProfileResponse getInDepthEnrichedProfile(String userId) {
        log.info("🔍 Fetching in-depth enriched profile for PRIMARY combination, user: {}", userId);

        try {
            UserProfile.ProfileCombination primaryCombination = getPrimaryCombination(userId);
            return getInDepthEnrichedProfile(userId, primaryCombination.getCombinationId());

        } catch (IllegalStateException e) {
            log.warn("No primary combination found for user {}: {}", userId, e.getMessage());
            return createErrorResponse("No primary profile combination set. Please set a primary combination first.");
        }
    }

    @Override
    public InDepthEnrichedProfileResponse getInDepthEnrichedProfile(String userId, String combinationId) {
        log.info("🔍 Fetching in-depth enriched profile for combination: {}, user: {}", combinationId, userId);

        try {
            // Get the specific combination
            UserProfile.ProfileCombination combination = profileCombinationService.getCombinationById(userId, combinationId);

            // Get the profiles for this combination
            GithubProfile githubProfile = githubProfileRepository.findByUserIdAndGithubUsername(
                            userId, combination.getGithubUsername())
                    .orElseThrow(() -> new IllegalStateException(
                            "GitHub profile not found: " + combination.getGithubUsername()));

            LeetcodeProfile leetcodeProfile = leetcodeProfileRepository.findByUserIdAndLeetcodeUsername(
                            userId, combination.getLeetcodeUsername())
                    .orElseThrow(() -> new IllegalStateException(
                            "LeetCode profile not found: " + combination.getLeetcodeUsername()));

            UserProfile userProfile = userProfileRepository.findById(userId)
                    .orElseThrow(() -> new IllegalStateException("User profile not found: " + userId));

            // Build the comprehensive response
            return buildInDepthResponse(userId, userProfile, githubProfile, leetcodeProfile, combination);

        } catch (IllegalStateException e) {
            log.warn("Data not found for combination {}: {}", combinationId, e.getMessage());
            return createErrorResponse(e.getMessage());
        } catch (Exception e) {
            log.error("❌ Error fetching in-depth enriched profile for combination {}: {}", combinationId, e.getMessage(), e);
            return createErrorResponse("Internal server error while fetching enriched profile");
        }
    }

    @Override
    public boolean hasCompleteDataForAnalysis(String userId) {
        try {
            UserProfile.ProfileCombination primaryCombination = getPrimaryCombination(userId);
            return hasCompleteDataForAnalysis(userId, primaryCombination.getCombinationId());
        } catch (IllegalStateException e) {
            return false;
        }
    }

    @Override
    public boolean hasCompleteDataForAnalysis(String userId, String combinationId) {
        try {
            UserProfile.ProfileCombination combination = profileCombinationService.getCombinationById(userId, combinationId);

            // Check GitHub data
            boolean hasGithub = githubProfileRepository.findByUserIdAndGithubUsername(
                            userId, combination.getGithubUsername())
                    .map(profile -> profile.getDerivedScore() != null) // Check if enriched by Gemini
                    .orElse(false);

            // Check LeetCode data
            boolean hasLeetcode = leetcodeProfileRepository.findByUserIdAndLeetcodeUsername(
                            userId, combination.getLeetcodeUsername())
                    .isPresent();

            // Check LeetCode rating (Gemini enrichment)
            boolean hasLeetcodeRating = leetcodeRatingRepository.findByUserId(userId)
                    .map(rating -> rating.getOverallScore() != null)
                    .orElse(false);

            return hasGithub && hasLeetcode && hasLeetcodeRating;

        } catch (Exception e) {
            log.warn("Error checking data completeness for combination {}: {}", combinationId, e.getMessage());
            return false;
        }
    }

    // ========== PRIVATE HELPER METHODS ==========

    private UserProfile.ProfileCombination getPrimaryCombination(String userId) {
        UserProfile userProfile = userProfileRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException("User profile not found: " + userId));

        return userProfile.getAnalyzedCombinations().stream()
                .filter(UserProfile.ProfileCombination::isPrimary)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No primary combination set for user: " + userId));
    }

    private InDepthEnrichedProfileResponse buildInDepthResponse(String userId, UserProfile userProfile,
                                                                GithubProfile githubProfile,
                                                                LeetcodeProfile leetcodeProfile,
                                                                UserProfile.ProfileCombination combination) {
        InDepthEnrichedProfileResponse response = new InDepthEnrichedProfileResponse();

        response.setUserId(userId);
        response.setEmail(userProfile.getEmail());
        response.setFullName(userProfile.getFullName());

        // Platform Status - based on the specific combination
        response.setPlatformStatus(buildPlatformStatus(userProfile, githubProfile, leetcodeProfile, combination));

        // GitHub In-Depth Analysis
        response.setGithubAnalysis(buildGithubInDepthAnalysis(githubProfile, combination));

        // LeetCode In-Depth Analysis
        response.setLeetcodeAnalysis(buildLeetcodeInDepthAnalysis(userId, leetcodeProfile, combination));

        // Skill Assessment - Using Gemini scores directly
        response.setSkillAssessment(buildSkillAssessment(githubProfile, leetcodeProfile, combination));

        // Combined Insights
        response.setCombinedInsights(buildCombinedInsights(githubProfile, leetcodeProfile, combination));

        // Metadata - include combination info
        response.setMetadata(buildAnalysisMetadata(githubProfile, leetcodeProfile, combination));

        log.info("✅ Successfully built in-depth enriched profile for combination: {} (Primary: {})",
                combination.getProfileName(), combination.isPrimary());
        return response;
    }

    private InDepthEnrichedProfileResponse.PlatformStatus buildPlatformStatus(UserProfile userProfile,
                                                                              GithubProfile githubProfile,
                                                                              LeetcodeProfile leetcodeProfile,
                                                                              UserProfile.ProfileCombination combination) {
        InDepthEnrichedProfileResponse.PlatformStatus status = new InDepthEnrichedProfileResponse.PlatformStatus();

        // GitHub Status for this combination
        status.setGithubConnected(userProfile.getIsGithubConnected());
        status.setGithubUsername(combination.getGithubUsername());
        status.setGithubLastSynced(githubProfile.getLastSyncedAt());
        status.setGithubEnriched(githubProfile.getDerivedScore() != null); // Gemini enrichment status

        // LeetCode Status for this combination
        status.setLeetcodeConnected(userProfile.getIsLeetcodeConnected());
        status.setLeetcodeUsername(combination.getLeetcodeUsername());
        status.setLeetcodeLastSynced(leetcodeProfile.getLastSyncedAt());
        status.setLeetcodeEnriched(leetcodeRatingRepository.findByUserId(userProfile.getId())
                .map(rating -> rating.getOverallScore() != null) // Gemini enrichment status
                .orElse(false));

        return status;
    }

    private InDepthEnrichedProfileResponse.GithubInDepthAnalysis buildGithubInDepthAnalysis(
            GithubProfile githubProfile, UserProfile.ProfileCombination combination) {
        InDepthEnrichedProfileResponse.GithubInDepthAnalysis analysis = new InDepthEnrichedProfileResponse.GithubInDepthAnalysis();

        // Profile Summary
        analysis.setProfileSummary(profileDataMapper.mapToGithubProfileDto(githubProfile));

        // Detailed Analytics
        analysis.setAnalytics(profileDataMapper.buildGitHubAnalytics(githubProfile));

        // Structure Analysis
        analysis.setRepoStructures(profileDataMapper.buildRepoStructureAnalysis(githubProfile));

        // AI Enrichment (Gemini scores)
        analysis.setDerivedScore(githubProfile.getDerivedScore());
        analysis.setDerivedLevel(githubProfile.getDerivedLevel());
        analysis.setGithubAnalysisReasoning(profileDataMapper.extractGithubAnalysisReasoning(githubProfile));
        analysis.setScoreCalculatedAt(githubProfile.getScoreCalculatedAt());

        return analysis;
    }

    private InDepthEnrichedProfileResponse.LeetcodeInDepthAnalysis buildLeetcodeInDepthAnalysis(
            String userId, LeetcodeProfile leetcodeProfile, UserProfile.ProfileCombination combination) {
        InDepthEnrichedProfileResponse.LeetcodeInDepthAnalysis analysis = new InDepthEnrichedProfileResponse.LeetcodeInDepthAnalysis();

        // Profile Summary
        analysis.setProfileSummary(profileDataMapper.mapToLeetcodeProfileDto(leetcodeProfile));

        // Detailed Analytics
        analysis.setAnalytics(profileDataMapper.buildLeetCodeAnalytics(leetcodeProfile));

        // AI Enrichment (Gemini scores)
        analysis.setGeminiRating(leetcodeRatingRepository.findByUserId(userId)
                .map(profileDataMapper::mapToLeetcodeRatingDto)
                .orElse(null));

        // Contest History - for this specific LeetCode username
        List<LeetcodeContestPerformance> contests = contestPerformanceRepository
                .findByUserIdAndLeetcodeUsernameOrderByContestTimeDesc(userId, combination.getLeetcodeUsername());
        analysis.setContestHistory(profileDataMapper.buildContestHistory(contests));

        return analysis;
    }

    private SkillAssessmentDTO buildSkillAssessment(GithubProfile githubProfile, LeetcodeProfile leetcodeProfile,
                                                    UserProfile.ProfileCombination combination) {
        SkillAssessmentDTO assessment = new SkillAssessmentDTO();

        // Build radar chart data using Gemini scores directly
        assessment.setRadarChart(buildRadarChartData(githubProfile, leetcodeProfile));

        // Build skill metrics using Gemini scores directly
        assessment.setSkillMetrics(buildSkillMetrics(githubProfile, leetcodeProfile));

        // Build improvement plan
        assessment.setImprovementPlan(buildImprovementPlan(githubProfile, leetcodeProfile, combination));

        return assessment;
    }

    private SkillAssessmentDTO.RadarChartDataDTO buildRadarChartData(GithubProfile githubProfile, LeetcodeProfile leetcodeProfile) {
        SkillAssessmentDTO.RadarChartDataDTO radarChart = new SkillAssessmentDTO.RadarChartDataDTO();

        // Define skill categories
        List<String> categories = Arrays.asList(
                "Problem Solving",
                "Algorithm Design",
                "Data Structures",
                "Code Quality",
                "Architecture",
                "Testing",
                "Documentation",
                "Project Management"
        );
        radarChart.setSkillCategories(categories);

        // Use Gemini scores directly instead of calculating
        List<Double> scores = getGeminiSkillScores(githubProfile, leetcodeProfile, categories);
        radarChart.setSkillScores(scores);

        // Calculate average score from Gemini scores
        double average = scores.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        radarChart.setAverageScore(Math.round(average * 100.0) / 100.0);

        return radarChart;
    }

    private List<Double> getGeminiSkillScores(GithubProfile githubProfile, LeetcodeProfile leetcodeProfile, List<String> categories) {
        List<Double> scores = new ArrayList<>();

        // Get LeetCode rating with Gemini scores
        Optional<LeetcodeRating> leetcodeRating = leetcodeRatingRepository.findByUserId(githubProfile.getUserId());

        for (String category : categories) {
            Double score = getGeminiScoreForCategory(category, githubProfile, leetcodeRating.orElse(null));
            scores.add(score != null ? score : 50.0); // Default to 50 if no Gemini score
        }

        return scores;
    }

    private Double getGeminiScoreForCategory(String category, GithubProfile githubProfile, LeetcodeRating leetcodeRating) {
        if (leetcodeRating == null) {
            return githubProfile.getDerivedScore() != null ? githubProfile.getDerivedScore().doubleValue() : 50.0;
        }

        switch (category) {
            case "Problem Solving":
                return leetcodeRating.getProblemSolvingScore();
            case "Algorithm Design":
                return leetcodeRating.getAlgorithmScore();
            case "Data Structures":
                return leetcodeRating.getDataStructureScore();
            case "Code Quality":
                return githubProfile.getDerivedScore() != null ? githubProfile.getDerivedScore().doubleValue() : 50.0;
            case "Architecture":
            case "Testing":
            case "Documentation":
            case "Project Management":
                // These would come from GitHub Gemini analysis
                return githubProfile.getDerivedScore() != null ? githubProfile.getDerivedScore().doubleValue() : 50.0;
            default:
                return 50.0;
        }
    }

    private List<SkillAssessmentDTO.SkillMetricDTO> buildSkillMetrics(GithubProfile githubProfile, LeetcodeProfile leetcodeProfile) {
        List<SkillAssessmentDTO.SkillMetricDTO> metrics = new ArrayList<>();

        // Get Gemini scores from LeetCode rating
        Optional<LeetcodeRating> leetcodeRating = leetcodeRatingRepository.findByUserId(githubProfile.getUserId());

        // Programming Languages - Use GitHub Gemini score
        metrics.add(createSkillMetric(
                "Programming Languages",
                githubProfile.getDerivedScore() != null ? githubProfile.getDerivedScore().doubleValue() : 50.0,
                getSkillLevel(githubProfile.getDerivedScore() != null ? githubProfile.getDerivedScore().doubleValue() : 50.0),
                "Diversity and proficiency in programming languages",
                "Based on Gemini analysis of GitHub repositories"
        ));

        // Algorithm Design - Use LeetCode Gemini score
        metrics.add(createSkillMetric(
                "Algorithm Design",
                leetcodeRating.map(LeetcodeRating::getAlgorithmScore).orElse(50.0),
                getSkillLevel(leetcodeRating.map(LeetcodeRating::getAlgorithmScore).orElse(50.0)),
                "Ability to design efficient algorithms",
                "Based on Gemini analysis of LeetCode performance"
        ));

        // Data Structures - Use LeetCode Gemini score
        metrics.add(createSkillMetric(
                "Data Structures",
                leetcodeRating.map(LeetcodeRating::getDataStructureScore).orElse(50.0),
                getSkillLevel(leetcodeRating.map(LeetcodeRating::getDataStructureScore).orElse(50.0)),
                "Knowledge and application of data structures",
                "Based on Gemini analysis of LeetCode topics"
        ));

        // Code Quality - Use GitHub Gemini score
        metrics.add(createSkillMetric(
                "Code Quality",
                githubProfile.getDerivedScore() != null ? githubProfile.getDerivedScore().doubleValue() : 50.0,
                getSkillLevel(githubProfile.getDerivedScore() != null ? githubProfile.getDerivedScore().doubleValue() : 50.0),
                "Overall code quality and best practices",
                "Based on Gemini analysis of GitHub repositories"
        ));

        return metrics;
    }

    private SkillAssessmentDTO.SkillMetricDTO createSkillMetric(String name, Double score, String level, String description, String trend) {
        SkillAssessmentDTO.SkillMetricDTO metric = new SkillAssessmentDTO.SkillMetricDTO();
        metric.setSkillName(name);
        metric.setScore(score);
        metric.setLevel(level);
        metric.setDescription(description);
        metric.setTrend(trend);
        return metric;
    }

    private String getSkillLevel(Double score) {
        if (score >= 90) return "EXPERT";
        else if (score >= 75) return "ADVANCED";
        else if (score >= 60) return "INTERMEDIATE";
        else if (score >= 40) return "BEGINNER";
        else return "NOVICE";
    }

    // ... [Keep all the remaining methods from your previous implementation that don't involve score calculation]
    // buildImprovementPlan, buildCombinedInsights, buildOverallAssessment, etc.

    private InDepthEnrichedProfileResponse.AnalysisMetadata buildAnalysisMetadata(
            GithubProfile githubProfile, LeetcodeProfile leetcodeProfile,
            UserProfile.ProfileCombination combination) {
        InDepthEnrichedProfileResponse.AnalysisMetadata metadata = new InDepthEnrichedProfileResponse.AnalysisMetadata();

        metadata.setGeneratedAt(LocalDateTime.now());
        metadata.setGithubLastAnalyzed(githubProfile.getScoreCalculatedAt());
        metadata.setLeetcodeLastAnalyzed(leetcodeProfile.getUpdatedAt());
        metadata.setDataFreshness(profileDataMapper.calculateDataFreshness(githubProfile, leetcodeProfile));
        metadata.setHasCompleteData(profileDataMapper.hasCompleteData(githubProfile, leetcodeProfile));
        metadata.setDataSources(Arrays.asList(
                "GitHub API (" + combination.getGithubUsername() + ")",
                "LeetCode API (" + combination.getLeetcodeUsername() + ")",
                "Gemini AI",
                "Structure Analysis"
        ));
        metadata.setAnalysisVersion("1.0");

        return metadata;
    }

    private InDepthEnrichedProfileResponse createErrorResponse(String errorMessage) {
        InDepthEnrichedProfileResponse errorResponse = new InDepthEnrichedProfileResponse();
        errorResponse.setSuccess(false);
        errorResponse.setMessage(errorMessage);
        return errorResponse;
    }
    // ========== COMBINED INSIGHTS METHODS ==========

    private InDepthEnrichedProfileResponse.CombinedInsights buildCombinedInsights(
            GithubProfile githubProfile, LeetcodeProfile leetcodeProfile,
            UserProfile.ProfileCombination combination) {
        InDepthEnrichedProfileResponse.CombinedInsights insights = new InDepthEnrichedProfileResponse.CombinedInsights();

        // Get Gemini AI insights from LeetCode rating
        Optional<LeetcodeRating> leetcodeRating = leetcodeRatingRepository.findByUserId(githubProfile.getUserId());

        insights.setOverallAssessment(buildOverallAssessment(githubProfile, leetcodeProfile, leetcodeRating.orElse(null), combination));
        insights.setTechnicalProficiency(buildTechnicalProficiency(leetcodeRating.orElse(null)));
        insights.setCareerRecommendations(buildCareerRecommendations(leetcodeRating.orElse(null), combination));

        return insights;
    }

    private InDepthEnrichedProfileResponse.OverallAssessment buildOverallAssessment(
            GithubProfile githubProfile, LeetcodeProfile leetcodeProfile,
            LeetcodeRating leetcodeRating, UserProfile.ProfileCombination combination) {
        InDepthEnrichedProfileResponse.OverallAssessment assessment = new InDepthEnrichedProfileResponse.OverallAssessment();

        if (leetcodeRating != null) {
            // Use Gemini AI scores directly
            assessment.setCombinedScore(leetcodeRating.getOverallScore());
            assessment.setSkillLevel(leetcodeRating.getSkillLevel());
            assessment.setPrimarySpecialization(leetcodeRating.getPrimarySpecialization());
            assessment.setDetailedAnalysis(leetcodeRating.getDetailedAnalysis());
            assessment.setKeyStrengths(leetcodeRating.getStrengths() != null ? leetcodeRating.getStrengths() : List.of());
            assessment.setGrowthAreas(leetcodeRating.getImprovementAreas() != null ? leetcodeRating.getImprovementAreas() : List.of());
        } else {
            // Fallback if no Gemini data
            assessment.setCombinedScore(50.0);
            assessment.setSkillLevel("BEGINNER");
            assessment.setPrimarySpecialization("Software Engineering");
            assessment.setDetailedAnalysis("Analysis pending Gemini AI processing");
            assessment.setKeyStrengths(List.of("Learning Ability", "Technical Foundation"));
            assessment.setGrowthAreas(List.of("Complete profile enrichment"));
        }

        return assessment;
    }

    private InDepthEnrichedProfileResponse.TechnicalProficiency buildTechnicalProficiency(LeetcodeRating leetcodeRating) {
        InDepthEnrichedProfileResponse.TechnicalProficiency proficiency = new InDepthEnrichedProfileResponse.TechnicalProficiency();

        if (leetcodeRating != null) {
            // These would be populated by Gemini AI analysis
            // For now, using simplified structure
            proficiency.setLanguageProficiency(new HashMap<>());
            proficiency.setFrameworkProficiency(new HashMap<>());
            proficiency.setArchitecturePatterns(new HashMap<>());
            proficiency.setProblemSolvingSkills(new HashMap<>());
        } else {
            // Default empty values
            proficiency.setLanguageProficiency(new HashMap<>());
            proficiency.setFrameworkProficiency(new HashMap<>());
            proficiency.setArchitecturePatterns(new HashMap<>());
            proficiency.setProblemSolvingSkills(new HashMap<>());
        }

        return proficiency;
    }

    private InDepthEnrichedProfileResponse.CareerRecommendations buildCareerRecommendations(
            LeetcodeRating leetcodeRating, UserProfile.ProfileCombination combination) {
        InDepthEnrichedProfileResponse.CareerRecommendations recommendations = new InDepthEnrichedProfileResponse.CareerRecommendations();

        if (leetcodeRating != null && leetcodeRating.getRecommendedTopics() != null) {
            // Use Gemini AI recommendations
            recommendations.setImmediateActions(List.of(
                    "Focus on recommended topics from AI analysis",
                    "Practice problems in identified weak areas",
                    "Review and implement AI suggestions"
            ));

            recommendations.setLongTermGoals(List.of(
                    "Master advanced topics suggested by AI",
                    "Build projects using recommended technologies",
                    "Prepare for technical interviews in focus areas"
            ));

            recommendations.setLearningPaths(buildCareerLearningPaths(leetcodeRating, combination));
            recommendations.setRecommendedTechnologies(leetcodeRating.getRecommendedTopics());
        } else {
            // Default recommendations
            recommendations.setImmediateActions(List.of(
                    "Complete profile enrichment process",
                    "Wait for AI analysis to generate personalized recommendations"
            ));

            recommendations.setLongTermGoals(List.of(
                    "Become a proficient software engineer",
                    "Master data structures and algorithms",
                    "Build comprehensive project portfolio"
            ));

            recommendations.setLearningPaths(buildDefaultLearningPaths(combination));
            recommendations.setRecommendedTechnologies(List.of("Java", "Python", "JavaScript", "SQL"));
        }

        return recommendations;
    }

    private List<InDepthEnrichedProfileResponse.LearningPath> buildCareerLearningPaths(
            LeetcodeRating leetcodeRating, UserProfile.ProfileCombination combination) {
        List<InDepthEnrichedProfileResponse.LearningPath> paths = new ArrayList<>();

        if (leetcodeRating != null && leetcodeRating.getRecommendedTopics() != null) {
            // Create learning paths based on AI recommendations
            for (int i = 0; i < Math.min(leetcodeRating.getRecommendedTopics().size(), 3); i++) {
                String topic = leetcodeRating.getRecommendedTopics().get(i);
                paths.add(createCareerLearningPath(
                        "Master " + topic,
                        "HIGH",
                        "3-6 months",
                        List.of("Online courses", "Practice problems", "Project implementation"),
                        "Achieve proficiency in " + topic + " as recommended by AI analysis"
                ));
            }
        }

        return paths.isEmpty() ? buildDefaultLearningPaths(combination) : paths;
    }

    private List<InDepthEnrichedProfileResponse.LearningPath> buildDefaultLearningPaths(UserProfile.ProfileCombination combination) {
        List<InDepthEnrichedProfileResponse.LearningPath> paths = new ArrayList<>();

        paths.add(createCareerLearningPath(
                "Software Engineering Fundamentals",
                "HIGH",
                "6-12 months",
                List.of("Data Structures", "Algorithms", "System Design"),
                "Build strong foundation in computer science fundamentals"
        ));

        return paths;
    }

    private InDepthEnrichedProfileResponse.LearningPath createCareerLearningPath(String topic, String priority, String timeline, List<String> resources, String targetOutcome) {
        InDepthEnrichedProfileResponse.LearningPath path = new InDepthEnrichedProfileResponse.LearningPath();
        path.setTopic(topic);
        path.setPriority(priority);
        path.setTimeline(timeline);
        path.setResources(resources);
        path.setTargetOutcome(targetOutcome);
        return path;
    }

// ========== IMPROVEMENT PLAN METHODS ==========

    private SkillAssessmentDTO.ImprovementPlanDTO buildImprovementPlan(GithubProfile githubProfile,
                                                                       LeetcodeProfile leetcodeProfile,
                                                                       UserProfile.ProfileCombination combination) {
        SkillAssessmentDTO.ImprovementPlanDTO plan = new SkillAssessmentDTO.ImprovementPlanDTO();

        // Get Gemini AI insights
        Optional<LeetcodeRating> leetcodeRating = leetcodeRatingRepository.findByUserId(githubProfile.getUserId());

        plan.setImmediateActions(buildImmediateActions(leetcodeRating.orElse(null), combination));
        plan.setLongTermGoals(buildLongTermGoals(leetcodeRating.orElse(null), combination));
        plan.setLearningPaths(buildLearningPaths(leetcodeRating.orElse(null), combination));

        return plan;
    }

    private List<SkillAssessmentDTO.RecommendationDTO> buildImmediateActions(LeetcodeRating leetcodeRating,
                                                                             UserProfile.ProfileCombination combination) {
        List<SkillAssessmentDTO.RecommendationDTO> actions = new ArrayList<>();

        if (leetcodeRating != null && leetcodeRating.getImprovementAreas() != null) {
            // Use Gemini AI improvement areas for immediate actions
            for (int i = 0; i < Math.min(leetcodeRating.getImprovementAreas().size(), 3); i++) {
                String area = leetcodeRating.getImprovementAreas().get(i);
                actions.add(createRecommendation(
                        "Improve " + area,
                        "Focus on " + area + " as identified by AI analysis",
                        "HIGH",
                        "2-4 weeks"
                ));
            }
        }

        // Add default actions if no AI data
        if (actions.isEmpty()) {
            actions.add(createRecommendation(
                    "Complete AI Analysis",
                    "Wait for Gemini AI to process your profile and generate personalized recommendations",
                    "HIGH",
                    "1-2 days"
            ));
        }

        return actions;
    }

    private List<SkillAssessmentDTO.RecommendationDTO> buildLongTermGoals(LeetcodeRating leetcodeRating,
                                                                          UserProfile.ProfileCombination combination) {
        List<SkillAssessmentDTO.RecommendationDTO> goals = new ArrayList<>();

        if (leetcodeRating != null && leetcodeRating.getRecommendedTopics() != null) {
            // Use Gemini AI recommended topics for long-term goals
            for (int i = 0; i < Math.min(leetcodeRating.getRecommendedTopics().size(), 3); i++) {
                String topic = leetcodeRating.getRecommendedTopics().get(i);
                goals.add(createRecommendation(
                        "Master " + topic,
                        "Achieve advanced proficiency in " + topic + " as recommended by AI",
                        "MEDIUM",
                        "6-12 months"
                ));
            }
        }

        // Add default goals if no AI data
        if (goals.isEmpty()) {
            goals.add(createRecommendation(
                    "Advanced Skill Development",
                    "Develop expertise in key software engineering areas",
                    "MEDIUM",
                    "6-12 months"
            ));
        }

        return goals;
    }

    private List<SkillAssessmentDTO.LearningPathDTO> buildLearningPaths(LeetcodeRating leetcodeRating,
                                                                        UserProfile.ProfileCombination combination) {
        List<SkillAssessmentDTO.LearningPathDTO> paths = new ArrayList<>();

        if (leetcodeRating != null && leetcodeRating.getRecommendedTopics() != null) {
            // Create learning paths based on AI recommendations
            for (int i = 0; i < Math.min(leetcodeRating.getRecommendedTopics().size(), 3); i++) {
                String topic = leetcodeRating.getRecommendedTopics().get(i);
                paths.add(createLearningPath(
                        topic + " Mastery",
                        List.of("Online courses", "Practice projects", "Technical reading"),
                        "ADVANCED",
                        "4-8 months"
                ));
            }
        }

        // Add default learning paths if no AI data
        if (paths.isEmpty()) {
            paths.add(createLearningPath(
                    "Software Engineering Fundamentals",
                    List.of("Data Structures & Algorithms", "System Design", "Clean Code"),
                    "INTERMEDIATE",
                    "6 months"
            ));
        }

        return paths;
    }

    private SkillAssessmentDTO.LearningPathDTO createLearningPath(String topic, List<String> resources, String targetSkillLevel, String timeline) {
        SkillAssessmentDTO.LearningPathDTO path = new SkillAssessmentDTO.LearningPathDTO();
        path.setTopic(topic);
        path.setResources(resources);
        path.setTargetSkillLevel(targetSkillLevel);
        path.setTimeline(timeline);
        return path;
    }

    private SkillAssessmentDTO.RecommendationDTO createRecommendation(String title, String description, String priority, String estimatedTime) {
        SkillAssessmentDTO.RecommendationDTO recommendation = new SkillAssessmentDTO.RecommendationDTO();
        recommendation.setTitle(title);
        recommendation.setDescription(description);
        recommendation.setPriority(priority);
        recommendation.setEstimatedTime(estimatedTime);
        return recommendation;
    }
    // InDepthEnrichedProfileServiceImpl.java
    @Override
    public InDepthEnrichedProfileResponse getInDepthEnrichedProfile(String userId,
                                                                    String githubUsername,
                                                                    String leetcodeUsername) {
        // find the combination that owns these two usernames
        UserProfile userProfile = userProfileRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException("User not found"));

        UserProfile.ProfileCombination combo =
                userProfile.getAnalyzedCombinations()
                        .stream()
                        .filter(c -> c.getGithubUsername().equalsIgnoreCase(githubUsername) &&
                                c.getLeetcodeUsername().equalsIgnoreCase(leetcodeUsername))
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException(
                                "No combination found for GitHub:" + githubUsername +
                                        " + LeetCode:" + leetcodeUsername));

        // delegate to existing 2-arg method
        return getInDepthEnrichedProfile(userId, combo.getCombinationId());
    }
}