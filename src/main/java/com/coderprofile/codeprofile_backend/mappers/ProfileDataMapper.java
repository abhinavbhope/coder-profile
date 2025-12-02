package com.coderprofile.codeprofile_backend.mappers;

import com.coderprofile.codeprofile_backend.DTO.*;
import com.coderprofile.codeprofile_backend.models.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
public class ProfileDataMapper {

    // ========== GITHUB MAPPING METHODS ==========

    public GithubProfileDto mapToGithubProfileDto(GithubProfile profile) {
        GithubProfileDto dto = new GithubProfileDto();
        dto.setGithubUsername(profile.getGithubUsername());
        dto.setPublicRepoCount(profile.getPublicRepoCount());
        dto.setFollowerCount(profile.getFollowerCount());
        dto.setTotalStars(profile.getTotalStars());
        dto.setLastYearCommits(profile.getLastYearCommits());
        dto.setPrimaryLanguage(profile.getPrimaryLanguage());
        dto.setPrimaryLanguagePct(profile.getPrimaryLanguagePct());
        dto.setDerivedScore(profile.getDerivedScore());
        dto.setDerivedLevel(profile.getDerivedLevel());
        dto.setScoreCalculatedAt(profile.getScoreCalculatedAt());

        // Map repos
        if (profile.getRepos() != null) {
            List<RepoDto> repos = profile.getRepos().stream()
                    .map(this::mapToRepoDto)
                    .collect(Collectors.toList());
            dto.setRepos(repos);
        }

        return dto;
    }

    public RepoDto mapToRepoDto(GithubProfile.RepoPrompt repoPrompt) {
        RepoDto dto = new RepoDto();
        dto.setRepoName(repoPrompt.getRepoName());
        dto.setPrimaryLanguage(repoPrompt.getPrimaryLanguage());
        dto.setStarCount(repoPrompt.getStarCount());
        dto.setForkCount(repoPrompt.getForkCount());
        dto.setCommitCount30d(repoPrompt.getCommitCount30d());
        dto.setTotalCommits(repoPrompt.getTotalCommits());
        dto.setHasReadme(repoPrompt.getHasReadme());
        dto.setHasTests(repoPrompt.getHasTests());
        dto.setHasDockerfile(repoPrompt.getHasDockerfile());
        dto.setHasCi(repoPrompt.getHasCi());
        dto.setRepoSizeKb(repoPrompt.getRepoSizeKb());
        dto.setTopics(repoPrompt.getTopics());
        dto.setRepositoryStructure(repoPrompt.getRepositoryStructure());
        dto.setArchitectureScore(repoPrompt.getArchitectureScore());
        dto.setCodeOrganizationScore(repoPrompt.getCodeOrganizationScore());
        dto.setTestingSetupScore(repoPrompt.getTestingSetupScore());
        dto.setDetectedPatterns(repoPrompt.getDetectedPatterns());
        dto.setQualityScore(repoPrompt.getQualityScore());
        dto.setQualityReason(repoPrompt.getQualityReason());

        return dto;
    }

    // ========== LEETCODE MAPPING METHODS ==========

    public LeetcodeProfileDto mapToLeetcodeProfileDto(LeetcodeProfile profile) {
        LeetcodeProfileDto dto = new LeetcodeProfileDto();
        dto.setLeetcodeUsername(profile.getLeetcodeUsername());
        dto.setRanking(profile.getRanking());
        dto.setReputation(profile.getReputation());

        if (profile.getProblemStats() != null) {
            ProblemStatsDto ps = new ProblemStatsDto();
            ps.setTotalSolved(profile.getProblemStats().getTotalSolved());
            ps.setEasySolved(profile.getProblemStats().getEasySolved());
            ps.setMediumSolved(profile.getProblemStats().getMediumSolved());
            ps.setHardSolved(profile.getProblemStats().getHardSolved());
            ps.setTotalSubmissions(profile.getProblemStats().getTotalSubmissions());
            ps.setAcceptedSubmissions(profile.getProblemStats().getAcceptedSubmissions());
            dto.setProblemStats(ps);
        }

        // Map BeatStats
        if (profile.getBeatStats() != null) {
            List<BeatStatsDto> beatStats = profile.getBeatStats().stream()
                    .map(b -> {
                        BeatStatsDto bd = new BeatStatsDto();
                        bd.setDifficulty(b.getDifficulty());
                        bd.setPercentage(b.getPercentage());
                        return bd;
                    }).collect(Collectors.toList());
            dto.setBeatStats(beatStats);
        }

        // Map ContestSummary
        if (profile.getContestSummary() != null) {
            ContestSummaryDto cs = new ContestSummaryDto();
            cs.setAttendedContestsCount(profile.getContestSummary().getAttendedContestsCount());
            cs.setRating(profile.getContestSummary().getRating());
            cs.setGlobalRanking(profile.getContestSummary().getGlobalRanking());
            cs.setTotalParticipants(profile.getContestSummary().getTotalParticipants());
            cs.setTopPercentage(profile.getContestSummary().getTopPercentage());
            dto.setContestSummary(cs);
        }

        // Map AllTopics
        if (profile.getAllTopics() != null) {
            List<ProblemTopicDto> topics = profile.getAllTopics().stream()
                    .map(t -> {
                        ProblemTopicDto td = new ProblemTopicDto();
                        td.setTopicName(t.getTopicName());
                        td.setTopicSlug(t.getTopicSlug());
                        td.setSolvedCount(t.getSolvedCount());
                        return td;
                    }).collect(Collectors.toList());
            dto.setAllTopics(topics);
        }

        // Map ActivityData
        if (profile.getActivityData() != null) {
            ActivityDataDto ad = new ActivityDataDto();
            ad.setActiveYears(profile.getActivityData().getActiveYears());
            ad.setStreak(profile.getActivityData().getStreak());
            ad.setTotalActiveDays(profile.getActivityData().getTotalActiveDays());
            ad.setSubmissionCalendar(profile.getActivityData().getSubmissionCalendar());

            if (profile.getActivityData().getDccBadges() != null) {
                List<BadgeDto> badges = profile.getActivityData().getDccBadges().stream()
                        .map(b -> {
                            BadgeDto bd = new BadgeDto();
                            bd.setTimestamp(b.getTimestamp());
                            bd.setName(b.getName());
                            bd.setIcon(b.getIcon());
                            return bd;
                        }).collect(Collectors.toList());
                ad.setDccBadges(badges);
            }
            dto.setActivityData(ad);
        }

        return dto;
    }

    public LeetcodeRatingDto mapToLeetcodeRatingDto(LeetcodeRating rating) {
        LeetcodeRatingDto dto = new LeetcodeRatingDto();
        dto.setLeetcodeUsername(rating.getLeetcodeUsername());
        dto.setOverallScore(rating.getOverallScore());
        dto.setProblemSolvingScore(rating.getProblemSolvingScore());
        dto.setAlgorithmScore(rating.getAlgorithmScore());
        dto.setDataStructureScore(rating.getDataStructureScore());
        dto.setContestPerformanceScore(rating.getContestPerformanceScore());
        dto.setSkillLevel(rating.getSkillLevel());
        dto.setPrimarySpecialization(rating.getPrimarySpecialization());
        dto.setStrengths(rating.getStrengths());
        dto.setImprovementAreas(rating.getImprovementAreas());
        dto.setRecommendedTopics(rating.getRecommendedTopics());
        dto.setDetailedAnalysis(rating.getDetailedAnalysis());
        dto.setCalculatedAt(rating.getCalculatedAt());

        return dto;
    }

    // ========== GITHUB ANALYTICS METHODS ==========

    public GitHubAnalyticsDTO buildGitHubAnalytics(GithubProfile githubProfile) {
        GitHubAnalyticsDTO analytics = new GitHubAnalyticsDTO();

        // Language Analysis
        analytics.setLanguageAnalysis(buildLanguageAnalysis(githubProfile));

        // Repository Quality
        analytics.setRepositoryQuality(buildRepositoryQuality(githubProfile));

        // Activity Metrics
        analytics.setActivityMetrics(buildActivityMetrics(githubProfile));

        // Feature Adoption
        analytics.setFeatureAdoption(buildFeatureAdoption(githubProfile));

        return analytics;
    }

    private GitHubAnalyticsDTO.LanguageAnalysisDTO buildLanguageAnalysis(GithubProfile githubProfile) {
        GitHubAnalyticsDTO.LanguageAnalysisDTO languageAnalysis = new GitHubAnalyticsDTO.LanguageAnalysisDTO();

        // Set primary language
        languageAnalysis.setPrimaryLanguage(githubProfile.getPrimaryLanguage());
        languageAnalysis.setPrimaryLanguagePct(githubProfile.getPrimaryLanguagePct());

        // Build language distribution (simplified)
        List<GitHubAnalyticsDTO.LanguageDistributionDTO> distribution = new ArrayList<>();
        if (githubProfile.getPrimaryLanguage() != null) {
            GitHubAnalyticsDTO.LanguageDistributionDTO primaryLang = new GitHubAnalyticsDTO.LanguageDistributionDTO();
            primaryLang.setLanguage(githubProfile.getPrimaryLanguage());
            primaryLang.setPercentage(githubProfile.getPrimaryLanguagePct());
            primaryLang.setBytes(100000L); // Example value
            primaryLang.setRepoCount(githubProfile.getPublicRepoCount());
            distribution.add(primaryLang);
        }

        // Add some common languages as examples
        if (!"JavaScript".equals(githubProfile.getPrimaryLanguage())) {
            GitHubAnalyticsDTO.LanguageDistributionDTO jsLang = new GitHubAnalyticsDTO.LanguageDistributionDTO();
            jsLang.setLanguage("JavaScript");
            jsLang.setPercentage(25.0);
            jsLang.setBytes(50000L);
            jsLang.setRepoCount(5);
            distribution.add(jsLang);
        }

        languageAnalysis.setDistribution(distribution);
        return languageAnalysis;
    }

    private GitHubAnalyticsDTO.RepositoryQualityDTO buildRepositoryQuality(GithubProfile githubProfile) {
        GitHubAnalyticsDTO.RepositoryQualityDTO repositoryQuality = new GitHubAnalyticsDTO.RepositoryQualityDTO();

        if (githubProfile.getRepos() != null && !githubProfile.getRepos().isEmpty()) {
            // Calculate average quality score
            double avgQuality = githubProfile.getRepos().stream()
                    .mapToDouble(repo -> repo.getQualityScore() != null ? repo.getQualityScore() : 0.0)
                    .average()
                    .orElse(0.0);
            repositoryQuality.setAverageQualityScore(avgQuality);

            // Build top repositories
            List<GitHubAnalyticsDTO.RepoScoreDTO> topRepos = githubProfile.getRepos().stream()
                    .sorted((r1, r2) -> Integer.compare(
                            r2.getQualityScore() != null ? r2.getQualityScore() : 0,
                            r1.getQualityScore() != null ? r1.getQualityScore() : 0
                    ))
                    .limit(5)
                    .map(this::mapToRepoScoreDto)
                    .collect(Collectors.toList());
            repositoryQuality.setTopRepositories(topRepos);

            // Build quality trend
            GitHubAnalyticsDTO.QualityTrendDTO trend = new GitHubAnalyticsDTO.QualityTrendDTO();
            trend.setWeeklyChange(5.2); // Example value
            trend.setTrendDirection("IMPROVING");
            repositoryQuality.setTrend(trend);
        }

        return repositoryQuality;
    }

    private GitHubAnalyticsDTO.RepoScoreDTO mapToRepoScoreDto(GithubProfile.RepoPrompt repo) {
        GitHubAnalyticsDTO.RepoScoreDTO dto = new GitHubAnalyticsDTO.RepoScoreDTO();
        dto.setRepoName(repo.getRepoName());
        dto.setQualityScore(repo.getQualityScore());
        dto.setQualityReason(repo.getQualityReason());
        dto.setPrimaryLanguage(repo.getPrimaryLanguage());
        dto.setStars(repo.getStarCount());
        return dto;
    }

    private GitHubAnalyticsDTO.ActivityMetricsDTO buildActivityMetrics(GithubProfile githubProfile) {
        GitHubAnalyticsDTO.ActivityMetricsDTO activityMetrics = new GitHubAnalyticsDTO.ActivityMetricsDTO();

        // Build commit activity (simplified)
        List<GitHubAnalyticsDTO.CommitActivityDTO> commitActivity = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            GitHubAnalyticsDTO.CommitActivityDTO activity = new GitHubAnalyticsDTO.CommitActivityDTO();
            activity.setDate(LocalDateTime.now().minusDays(i).toString());
            activity.setCommitCount((int) (Math.random() * 10)); // Example data
            commitActivity.add(activity);
        }
        activityMetrics.setLast30DaysCommits(commitActivity);

        // Calculate totals
        int totalCommits30d = commitActivity.stream()
                .mapToInt(GitHubAnalyticsDTO.CommitActivityDTO::getCommitCount)
                .sum();
        activityMetrics.setTotalCommits30d(totalCommits30d);
        activityMetrics.setWeeklyAverage(totalCommits30d / 4);

        return activityMetrics;
    }

    private GitHubAnalyticsDTO.FeatureAdoptionDTO buildFeatureAdoption(GithubProfile githubProfile) {
        GitHubAnalyticsDTO.FeatureAdoptionDTO featureAdoption = new GitHubAnalyticsDTO.FeatureAdoptionDTO();

        if (githubProfile.getRepos() != null && !githubProfile.getRepos().isEmpty()) {
            long totalRepos = githubProfile.getRepos().size();
            long reposWithReadme = githubProfile.getRepos().stream()
                    .filter(repo -> Boolean.TRUE.equals(repo.getHasReadme()))
                    .count();
            long reposWithTests = githubProfile.getRepos().stream()
                    .filter(repo -> Boolean.TRUE.equals(repo.getHasTests()))
                    .count();
            long reposWithDocker = githubProfile.getRepos().stream()
                    .filter(repo -> Boolean.TRUE.equals(repo.getHasDockerfile()))
                    .count();
            long reposWithCI = githubProfile.getRepos().stream()
                    .filter(repo -> Boolean.TRUE.equals(repo.getHasCi()))
                    .count();

            featureAdoption.setReposWithReadme((int) reposWithReadme);
            featureAdoption.setReposWithTests((int) reposWithTests);
            featureAdoption.setReposWithDocker((int) reposWithDocker);
            featureAdoption.setReposWithCI((int) reposWithCI);
            featureAdoption.setReadmeCoverage((double) reposWithReadme / totalRepos * 100);
            featureAdoption.setTestCoverage((double) reposWithTests / totalRepos * 100);
        }

        return featureAdoption;
    }

    // ========== LEETCODE ANALYTICS METHODS ==========

    public LeetCodeAnalyticsDTO buildLeetCodeAnalytics(LeetcodeProfile leetcodeProfile) {
        LeetCodeAnalyticsDTO analytics = new LeetCodeAnalyticsDTO();

        // Problem Solving Analytics
        analytics.setProblemSolving(buildProblemSolvingAnalytics(leetcodeProfile));

        // Contest Performance Analytics
        analytics.setContestPerformance(buildContestPerformanceAnalytics(leetcodeProfile));

        // Topic Analysis
        analytics.setTopicAnalysis(buildTopicAnalysis(leetcodeProfile));

        // Activity Pattern
        analytics.setActivityPattern(buildActivityPattern(leetcodeProfile));

        return analytics;
    }

    private LeetCodeAnalyticsDTO.ProblemSolvingDTO buildProblemSolvingAnalytics(LeetcodeProfile profile) {
        LeetCodeAnalyticsDTO.ProblemSolvingDTO problemSolving = new LeetCodeAnalyticsDTO.ProblemSolvingDTO();

        if (profile.getProblemStats() != null) {
            // Difficulty Breakdown
            LeetCodeAnalyticsDTO.DifficultyBreakdownDTO difficultyBreakdown = new LeetCodeAnalyticsDTO.DifficultyBreakdownDTO();
            difficultyBreakdown.setEasySolved(profile.getProblemStats().getEasySolved());
            difficultyBreakdown.setMediumSolved(profile.getProblemStats().getMediumSolved());
            difficultyBreakdown.setHardSolved(profile.getProblemStats().getHardSolved());
            difficultyBreakdown.setTotalSolved(profile.getProblemStats().getTotalSolved());

            // Calculate percentages
            Map<String, Double> percentages = new HashMap<>();
            if (profile.getProblemStats().getTotalSolved() > 0) {
                percentages.put("Easy", (double) profile.getProblemStats().getEasySolved() / profile.getProblemStats().getTotalSolved() * 100);
                percentages.put("Medium", (double) profile.getProblemStats().getMediumSolved() / profile.getProblemStats().getTotalSolved() * 100);
                percentages.put("Hard", (double) profile.getProblemStats().getHardSolved() / profile.getProblemStats().getTotalSolved() * 100);
            }
            difficultyBreakdown.setDifficultyPercentages(percentages);

            problemSolving.setDifficultyBreakdown(difficultyBreakdown);

            // Acceptance Stats
            LeetCodeAnalyticsDTO.AcceptanceStatsDTO acceptanceStats = new LeetCodeAnalyticsDTO.AcceptanceStatsDTO();
            acceptanceStats.setTotalSubmissions(profile.getProblemStats().getTotalSubmissions());
            acceptanceStats.setAcceptedSubmissions(profile.getProblemStats().getAcceptedSubmissions());

            if (profile.getProblemStats().getTotalSubmissions() > 0) {
                acceptanceStats.setAcceptanceRate((double) profile.getProblemStats().getAcceptedSubmissions() / profile.getProblemStats().getTotalSubmissions() * 100);
            }

            // Beat Percentages from BeatStats
            if (profile.getBeatStats() != null) {
                Map<String, Double> beatPercentages = profile.getBeatStats().stream()
                        .collect(Collectors.toMap(
                                LeetcodeProfile.BeatStats::getDifficulty,
                                LeetcodeProfile.BeatStats::getPercentage
                        ));
                acceptanceStats.setBeatPercentages(beatPercentages);
            }

            problemSolving.setAcceptanceStats(acceptanceStats);
        }

        return problemSolving;
    }

    private LeetCodeAnalyticsDTO.ContestPerformanceDTO buildContestPerformanceAnalytics(LeetcodeProfile profile) {
        LeetCodeAnalyticsDTO.ContestPerformanceDTO contestPerformance = new LeetCodeAnalyticsDTO.ContestPerformanceDTO();

        if (profile.getContestSummary() != null) {
            contestPerformance.setCurrentRating(profile.getContestSummary().getRating());
            contestPerformance.setAttendedContests(profile.getContestSummary().getAttendedContestsCount());
            contestPerformance.setGlobalRanking(profile.getContestSummary().getGlobalRanking());
            contestPerformance.setTopPercentage(profile.getContestSummary().getTopPercentage());
        }

        return contestPerformance;
    }

    private LeetCodeAnalyticsDTO.TopicAnalysisDTO buildTopicAnalysis(LeetcodeProfile profile) {
        LeetCodeAnalyticsDTO.TopicAnalysisDTO topicAnalysis = new LeetCodeAnalyticsDTO.TopicAnalysisDTO();

        if (profile.getAllTopics() != null) {
            // Topic solved counts
            Map<String, Integer> topicSolvedCounts = profile.getAllTopics().stream()
                    .collect(Collectors.toMap(
                            LeetcodeProfile.ProblemTopic::getTopicName,
                            LeetcodeProfile.ProblemTopic::getSolvedCount
                    ));
            topicAnalysis.setTopicSolvedCounts(topicSolvedCounts);

            // Top topics (top 5 by solved count)
            List<LeetCodeAnalyticsDTO.TopicPerformanceDTO> topTopics = profile.getAllTopics().stream()
                    .sorted((t1, t2) -> Integer.compare(t2.getSolvedCount(), t1.getSolvedCount()))
                    .limit(5)
                    .map(this::mapToTopicPerformance)
                    .collect(Collectors.toList());
            topicAnalysis.setTopTopics(topTopics);

            // Weak topics (bottom 5 by solved count, but only if user has attempted)
            List<LeetCodeAnalyticsDTO.TopicPerformanceDTO> weakTopics = profile.getAllTopics().stream()
                    .filter(topic -> topic.getSolvedCount() > 0)
                    .sorted(Comparator.comparingInt(LeetcodeProfile.ProblemTopic::getSolvedCount))
                    .limit(5)
                    .map(this::mapToTopicPerformance)
                    .collect(Collectors.toList());
            topicAnalysis.setWeakTopics(weakTopics);
        }

        return topicAnalysis;
    }

    private LeetCodeAnalyticsDTO.TopicPerformanceDTO mapToTopicPerformance(LeetcodeProfile.ProblemTopic topic) {
        LeetCodeAnalyticsDTO.TopicPerformanceDTO performance = new LeetCodeAnalyticsDTO.TopicPerformanceDTO();
        performance.setTopicName(topic.getTopicName());
        performance.setSolvedCount(topic.getSolvedCount());
        performance.setProficiency(calculateTopicProficiency(topic.getSolvedCount()));
        performance.setTrend("STABLE"); // This would require historical data
        return performance;
    }

    private Double calculateTopicProficiency(Integer solvedCount) {
        if (solvedCount == null) return 0.0;
        if (solvedCount >= 50) return 90.0;
        if (solvedCount >= 20) return 70.0;
        if (solvedCount >= 10) return 50.0;
        if (solvedCount >= 5) return 30.0;
        return 10.0;
    }

    private LeetCodeAnalyticsDTO.ActivityPatternDTO buildActivityPattern(LeetcodeProfile profile) {
        LeetCodeAnalyticsDTO.ActivityPatternDTO activityPattern = new LeetCodeAnalyticsDTO.ActivityPatternDTO();

        if (profile.getActivityData() != null) {
            activityPattern.setSubmissionCalendar(profile.getActivityData().getSubmissionCalendar());
            activityPattern.setCurrentStreak(profile.getActivityData().getStreak());
            activityPattern.setTotalActiveDays(profile.getActivityData().getTotalActiveDays());

            // Calculate longest streak (you might need to store this separately)
            activityPattern.setLongestStreak(profile.getActivityData().getStreak()); // Using current as longest for now

            // Build weekly activity from submission calendar
            activityPattern.setWeeklyActivity(buildWeeklyActivity(profile.getActivityData().getSubmissionCalendar()));
        }

        return activityPattern;
    }

    private List<LeetCodeAnalyticsDTO.DailyActivityDTO> buildWeeklyActivity(Map<String, Integer> submissionCalendar) {
        // Implementation to convert submission calendar to weekly activity
        // This is a simplified version - you might want more sophisticated logic
        return Arrays.asList(
                createDailyActivity("Monday", 5, 3),
                createDailyActivity("Tuesday", 8, 5),
                createDailyActivity("Wednesday", 6, 4),
                createDailyActivity("Thursday", 7, 4),
                createDailyActivity("Friday", 4, 2),
                createDailyActivity("Saturday", 10, 6),
                createDailyActivity("Sunday", 3, 2)
        );
    }

    private LeetCodeAnalyticsDTO.DailyActivityDTO createDailyActivity(String day, Integer submissionCount, Integer problemCount) {
        LeetCodeAnalyticsDTO.DailyActivityDTO activity = new LeetCodeAnalyticsDTO.DailyActivityDTO();
        activity.setDay(day);
        activity.setSubmissionCount(submissionCount);
        activity.setProblemCount(problemCount);
        return activity;
    }

    // ========== CONTEST HISTORY METHODS ==========

    public List<InDepthEnrichedProfileResponse.ContestPerformance> buildContestHistory(List<LeetcodeContestPerformance> contests) {
        if (contests == null || contests.isEmpty()) {
            return buildSampleContestHistory(); // Return sample data if real data not available
        }

        return contests.stream()
                .map(this::mapToContestPerformance)
                .collect(Collectors.toList());
    }

    private InDepthEnrichedProfileResponse.ContestPerformance mapToContestPerformance(LeetcodeContestPerformance contest) {
        InDepthEnrichedProfileResponse.ContestPerformance performance = new InDepthEnrichedProfileResponse.ContestPerformance();

        performance.setContestName(contest.getContestName());
        performance.setRating(contest.getRating() != null ? contest.getRating().doubleValue() : null);
        performance.setRank(contest.getRank());
        performance.setProblemsSolved(contest.getProblemsSolved());
        performance.setContestTime(contest.getContestTime());
        performance.setPerformanceLevel(calculatePerformanceLevel(contest.getRank(), contest.getProblemsSolved()));

        return performance;
    }

    private String calculatePerformanceLevel(Integer rank, Integer problemsSolved) {
        if (rank == null || problemsSolved == null) return "UNKNOWN";

        if (rank <= 1000) return "EXCELLENT";
        else if (rank <= 5000) return "GOOD";
        else if (rank <= 20000) return "AVERAGE";
        else return "BEGINNER";
    }

    private List<InDepthEnrichedProfileResponse.ContestPerformance> buildSampleContestHistory() {
        // Return sample contest data for development/demo purposes
        List<InDepthEnrichedProfileResponse.ContestPerformance> sampleContests = new ArrayList<>();

        sampleContests.add(createSampleContest("Weekly Contest 385", 1850.0, 1250, 3, "EXCELLENT"));
        sampleContests.add(createSampleContest("Biweekly Contest 124", 1750.0, 3500, 2, "GOOD"));
        sampleContests.add(createSampleContest("Weekly Contest 384", 1650.0, 8500, 2, "AVERAGE"));
        sampleContests.add(createSampleContest("Biweekly Contest 123", 1550.0, 12000, 1, "AVERAGE"));

        return sampleContests;
    }

    private InDepthEnrichedProfileResponse.ContestPerformance createSampleContest(String name, Double rating, Integer rank, Integer problemsSolved, String performanceLevel) {
        InDepthEnrichedProfileResponse.ContestPerformance contest = new InDepthEnrichedProfileResponse.ContestPerformance();
        contest.setContestName(name);
        contest.setRating(rating);
        contest.setRank(rank);
        contest.setProblemsSolved(problemsSolved);
        contest.setContestTime(System.currentTimeMillis() - (long) (Math.random() * 1000000000L));
        contest.setPerformanceLevel(performanceLevel);
        return contest;
    }

    // ========== REPOSITORY STRUCTURE ANALYSIS ==========

    public List<InDepthEnrichedProfileResponse.RepoStructureAnalysis> buildRepoStructureAnalysis(GithubProfile githubProfile) {
        if (githubProfile.getRepos() == null) {
            return Collections.emptyList();
        }

        return githubProfile.getRepos().stream()
                .filter(repo -> repo.getRepositoryStructure() != null)
                .map(repo -> {
                    InDepthEnrichedProfileResponse.RepoStructureAnalysis analysis = new InDepthEnrichedProfileResponse.RepoStructureAnalysis();
                    analysis.setRepoName(repo.getRepoName());
                    analysis.setRepositoryStructure(repo.getRepositoryStructure());
                    analysis.setArchitectureScore(repo.getArchitectureScore());
                    analysis.setCodeOrganizationScore(repo.getCodeOrganizationScore());
                    analysis.setTestingSetupScore(repo.getTestingSetupScore());
                    analysis.setDetectedPatterns(repo.getDetectedPatterns());
                    analysis.setQualityReason(repo.getQualityReason());
                    analysis.setQualityScore(repo.getQualityScore());
                    return analysis;
                })
                .collect(Collectors.toList());
    }

    public String extractGithubAnalysisReasoning(GithubProfile githubProfile) {
        if (githubProfile.getRepos() != null) {
            return githubProfile.getRepos().stream()
                    .filter(repo -> repo.getQualityReason() != null && !repo.getQualityReason().isEmpty())
                    .map(GithubProfile.RepoPrompt::getQualityReason)
                    .collect(Collectors.joining(" "));
        }
        return "No detailed reasoning available";
    }

    // ========== UTILITY METHODS ==========

    public String calculateDataFreshness(GithubProfile githubProfile, LeetcodeProfile leetcodeProfile) {
        LocalDateTime now = LocalDateTime.now();
        long githubHours = githubProfile.getLastSyncedAt() != null ?
                java.time.Duration.between(githubProfile.getLastSyncedAt(), now).toHours() : 999;
        long leetcodeHours = leetcodeProfile.getLastSyncedAt() != null ?
                java.time.Duration.between(leetcodeProfile.getLastSyncedAt(), now).toHours() : 999;

        long maxHours = Math.max(githubHours, leetcodeHours);

        if (maxHours < 24) return "FRESH";
        else if (maxHours < 168) return "RECENT";
        else return "STALE";
    }

    public boolean hasCompleteData(GithubProfile githubProfile, LeetcodeProfile leetcodeProfile) {
        return githubProfile.getDerivedScore() != null &&
                leetcodeProfile.getProblemStats() != null &&
                leetcodeProfile.getProblemStats().getTotalSolved() != null;
    }
}