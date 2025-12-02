package com.coderprofile.codeprofile_backend.ClientApis;

import com.coderprofile.codeprofile_backend.models.GithubProfile;
import com.coderprofile.codeprofile_backend.repository.GithubProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class GithubDataExtractionService {

    private final GithubProfileRepository githubProfileRepository;

    /**
     * INTERNAL USE ONLY - Extract GitHub data for open source matching
     */
    public GithubSearchCriteria extractSearchCriteria(String userId) {
        GithubProfile githubProfile = githubProfileRepository.findByUserIdAndIsPrimaryTrue(userId)
                .orElseThrow(() -> new IllegalArgumentException("No primary GitHub profile found for user: " + userId));

        return extractFromGithubProfile(githubProfile);
    }

    /**
     * Extract all necessary data from enriched GitHub profile
     */
    private GithubSearchCriteria extractFromGithubProfile(GithubProfile githubProfile) {
        GithubSearchCriteria criteria = new GithubSearchCriteria();

        // 1. Extract Tech Stack
        extractTechStack(criteria, githubProfile);

        // 2. Extract Architecture Patterns
        extractArchitecturePatterns(criteria, githubProfile);

        // 3. Extract Repository Data for Domain Analysis
        extractRepositoryData(criteria, githubProfile);

        // 4. Extract Skill Level
        extractSkillLevel(criteria, githubProfile);

        log.info("✅ Extracted GitHub search criteria for user: {}", githubProfile.getUserId());
        return criteria;
    }

    private void extractTechStack(GithubSearchCriteria criteria, GithubProfile githubProfile) {
        criteria.setPrimaryLanguage(githubProfile.getPrimaryLanguage());
        criteria.setPrimaryLanguagePct(githubProfile.getPrimaryLanguagePct());

        // Extract all languages from repos
        if (githubProfile.getRepos() != null) {
            Set<String> allLanguages = githubProfile.getRepos().stream()
                    .map(GithubProfile.RepoPrompt::getPrimaryLanguage)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());

            criteria.setLanguages(new ArrayList<>(allLanguages));
        } else {
            criteria.setLanguages(List.of());
        }
    }

    private void extractArchitecturePatterns(GithubSearchCriteria criteria, GithubProfile githubProfile) {
        Set<String> allPatterns = new HashSet<>();

        if (githubProfile.getRepos() != null) {
            githubProfile.getRepos().forEach(repo -> {
                if (repo.getDetectedPatterns() != null) {
                    allPatterns.addAll(repo.getDetectedPatterns());
                }
            });
        }

        criteria.setDetectedPatterns(new ArrayList<>(allPatterns));

        // Determine primary architecture from repository structures
        if (githubProfile.getRepos() != null) {
            String primaryArch = githubProfile.getRepos().stream()
                    .filter(repo -> repo.getRepositoryStructure() != null)
                    .map(repo -> repo.getRepositoryStructure().getPrimaryArchitecture())
                    .filter(arch -> arch != null && !arch.equals("Unknown"))
                    .findFirst()
                    .orElse("Standard");
            criteria.setPrimaryArchitecture(primaryArch);
        }
    }

    private void extractRepositoryData(GithubSearchCriteria criteria, GithubProfile githubProfile) {
        if (githubProfile.getRepos() != null) {
            List<RepoData> repoDataList = githubProfile.getRepos().stream()
                    .map(this::mapToRepoData)
                    .collect(Collectors.toList());
            criteria.setRepositories(repoDataList);
        } else {
            criteria.setRepositories(List.of());
        }
    }

    private RepoData mapToRepoData(GithubProfile.RepoPrompt repoPrompt) {
        RepoData repoData = new RepoData();
        repoData.setRepoName(repoPrompt.getRepoName());
        repoData.setPrimaryLanguage(repoPrompt.getPrimaryLanguage());
        repoData.setTopics(parseTopics(repoPrompt.getTopics()));
        repoData.setDetectedPatterns(repoPrompt.getDetectedPatterns());
        repoData.setStarCount(repoPrompt.getStarCount());
        repoData.setArchitectureScore(repoPrompt.getArchitectureScore());
        repoData.setTestingSetupScore(repoPrompt.getTestingSetupScore());
        repoData.setHasTests(repoPrompt.getHasTests());
        repoData.setHasDockerfile(repoPrompt.getHasDockerfile());

        // 🆕 ADD: Repository Structure - Critical for domain analysis
        repoData.setRepositoryStructure(repoPrompt.getRepositoryStructure());

        return repoData;
    }

    private List<String> parseTopics(String topics) {
        if (topics == null || topics.trim().isEmpty()) {
            return List.of();
        }
        return Arrays.stream(topics.split(","))
                .map(String::trim)
                .filter(topic -> !topic.isEmpty())
                .collect(Collectors.toList());
    }

    private void extractSkillLevel(GithubSearchCriteria criteria, GithubProfile githubProfile) {
        criteria.setDerivedScore(githubProfile.getDerivedScore());
        criteria.setDerivedLevel(githubProfile.getDerivedLevel());
        criteria.setPublicRepoCount(githubProfile.getPublicRepoCount());
        criteria.setTotalStars(githubProfile.getTotalStars());
    }
}