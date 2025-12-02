package com.coderprofile.codeprofile_backend.serviceImpl;

import com.coderprofile.codeprofile_backend.ClientApis.GithubApiClient;
import com.coderprofile.codeprofile_backend.ClientApis.GitHubStructureService;
import com.coderprofile.codeprofile_backend.DTO.GithubFetchResponseDto;
import com.coderprofile.codeprofile_backend.DTO.GithubRepoDto;
import com.coderprofile.codeprofile_backend.exception.ProfileLimitExceededException;
import com.coderprofile.codeprofile_backend.models.GithubProfile;
import com.coderprofile.codeprofile_backend.models.RepositoryStructure;
import com.coderprofile.codeprofile_backend.repository.GithubProfileRepository;
import com.coderprofile.codeprofile_backend.service.GithubFetchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class GithubFetchServiceImpl implements GithubFetchService {

    private final GithubProfileRepository githubProfileRepo;
    private final GithubApiClient githubApiClient;
    private final GitHubStructureService gitHubStructureService;

    private static final int MAX_PROFILES_PER_USER = 5;
    private static final int MAX_REPOS_FOR_STRUCTURE_ANALYSIS = 10;

    @Override
    @Transactional
    public void fetchAndSave(String githubUsername, String userId, String profileName, boolean makePrimary) {
        final String finalGithubUsername = githubUsername.toLowerCase(Locale.ROOT);

        // ✅ Enforce max profile limit
        boolean exists = githubProfileRepo.findByUserIdAndGithubUsername(userId, finalGithubUsername).isPresent();
        if (!exists && githubProfileRepo.countByUserId(userId) >= MAX_PROFILES_PER_USER) {
            throw new ProfileLimitExceededException("You already have " + MAX_PROFILES_PER_USER + " GitHub profiles.");
        }

        // ✅ Reuse existing profile or create new
        GithubProfile profile = githubProfileRepo
                .findByUserIdAndGithubUsername(userId, finalGithubUsername)
                .orElseGet(() -> newProfile(finalGithubUsername, userId, profileName));

        // ✅ Handle 'makePrimary' properly
        if (makePrimary) {
            // Unset all other primary profiles for this user
            githubProfileRepo.unsetAllPrimaryByUserId(userId);
            profile.setPrimary(true);
        }

        GithubFetchResponseDto dto = githubApiClient.fetchUserAndRepos(finalGithubUsername);
        if (dto == null || dto.getUser() == null) {
            log.error("GitHub API returned null for {}", finalGithubUsername);
            throw new IllegalArgumentException("GitHub user not found");
        }

        populateFromDto(profile, dto);
        githubProfileRepo.save(profile);

        log.info("✅ Saved GitHub profile '{}' for user {}", finalGithubUsername, userId);

        // 🔥 Async structure analysis (non-blocking)
        analyzeTopRepositoriesAsync(profile);
    }


    private GithubProfile newProfile(String githubUsername, String userId, String profileName) {
        GithubProfile p = new GithubProfile();
        p.setUserId(userId);
        p.setGithubUsername(githubUsername);
        p.setProfileName(Optional.ofNullable(profileName).orElse(githubUsername));
        p.setPrimary(false);
        p.setVisible(true);
        p.setCreatedAt(LocalDateTime.now());
        return p;
    }

    private void populateFromDto(GithubProfile profile, GithubFetchResponseDto dto) {
        profile.setGithubUsername(dto.getUser().getLogin());
        profile.setPublicRepoCount(dto.getUser().getPublicRepos());
        profile.setFollowerCount(dto.getUser().getFollowers());

        int totalStars = dto.getRepos().stream()
                .mapToInt(r -> Optional.ofNullable(r.getStargazersCount()).orElse(0))
                .sum();
        int totalCommits = dto.getRepos().stream()
                .mapToInt(r -> Optional.ofNullable(r.getCommitCount30d()).orElse(0))
                .sum();

        profile.setTotalStars(totalStars);
        profile.setLastYearCommits(totalCommits);

        // ✅ Aggregate languages
        Map<String, Long> langBytes = new HashMap<>();
        dto.getRepos().forEach(r -> {
            if (r.getLanguages() != null) {
                r.getLanguages().forEach((lang, bytes) -> {
                    long b = bytes instanceof Number ? ((Number) bytes).longValue() : 0L;
                    langBytes.merge(lang, b, Long::sum);
                });
            }
        });

        Map.Entry<String, Long> topLang = langBytes.entrySet()
                .stream()
                .max(Map.Entry.comparingByValue())
                .orElse(Map.entry("Unknown", 1L));

        long total = langBytes.values().stream().mapToLong(Long::longValue).sum();
        double pct = total == 0 ? 0.0 : (topLang.getValue() * 100.0 / total);

        profile.setPrimaryLanguage(topLang.getKey());
        profile.setPrimaryLanguagePct(Math.round(pct * 100.0) / 100.0);

        // ✅ Build repo data
        List<GithubProfile.RepoPrompt> repoPrompts = dto.getRepos().stream()
                .map(this::mapToRepoPrompt)
                .collect(Collectors.toList());

        profile.setRepos(repoPrompts);
        profile.setLastSyncedAt(LocalDateTime.now());
        profile.setDefaultBranchHeadSha("TODO_FETCH_DEFAULT_BRANCH_SHA");
    }

    private GithubProfile.RepoPrompt mapToRepoPrompt(GithubRepoDto r) {
        GithubProfile.RepoPrompt rp = new GithubProfile.RepoPrompt();
        rp.setRepoName(r.getName());
        rp.setPrimaryLanguage(r.getLanguage());
        rp.setStarCount(r.getStargazersCount());
        rp.setForkCount(r.getForksCount());
        rp.setCommitCount30d(r.getCommitCount30d());
        rp.setTotalCommits(Optional.ofNullable(r.getTotalCommits()).orElse(0));
        rp.setRepoSizeKb(r.getSize());
        rp.setHasReadme(fileExists(r, "README.md"));
        rp.setHasTests(dirExists(r, "test") || dirExists(r, "tests"));
        rp.setHasDockerfile(fileExists(r, "Dockerfile"));
        rp.setHasCi(fileExists(r, ".github/workflows"));
        rp.setTopics(r.getTopics() == null ? "" : String.join(",", r.getTopics()));

        // Initialize analysis fields
        rp.setRepositoryStructure(null); // ✅ CORRECT FIELD NAME
        rp.setArchitectureScore(null);
        rp.setCodeOrganizationScore(null);
        rp.setTestingSetupScore(null);
        rp.setDetectedPatterns(null);

        return rp;
    }

    /** ✅ Async and rate-limited structure analysis */
    @Async
    public CompletableFuture<Void> analyzeTopRepositoriesAsync(GithubProfile profile) {
        List<GithubProfile.RepoPrompt> repos = profile.getRepos();
        if (repos == null || repos.isEmpty()) return CompletableFuture.completedFuture(null);

        List<GithubProfile.RepoPrompt> topRepos = repos.stream()
                .sorted(Comparator
                        .comparing((GithubProfile.RepoPrompt r) -> Optional.ofNullable(r.getStarCount()).orElse(0))
                        .reversed()
                        .thenComparing(r -> Optional.ofNullable(r.getCommitCount30d()).orElse(0), Comparator.reverseOrder()))
                .limit(MAX_REPOS_FOR_STRUCTURE_ANALYSIS)
                .collect(Collectors.toList());

        log.info("🚀 Starting async structure analysis for {} repos of {}", topRepos.size(), profile.getGithubUsername());

        return CompletableFuture.runAsync(() -> {
            for (GithubProfile.RepoPrompt repo : topRepos) {
                try {
                    RepositoryStructure structure = gitHubStructureService.analyzeRepositoryStructure(
                            profile.getGithubUsername(), repo.getRepoName());

                    repo.setRepositoryStructure(structure); // ✅ CORRECT FIELD NAME
                    log.info("✅ Analyzed {}/{} — {} files, architecture: {}",
                            profile.getGithubUsername(), repo.getRepoName(),
                            structure.getTotalFiles(), structure.getPrimaryArchitecture());

                    Thread.sleep(400); // slight pause to avoid rate limits

                } catch (Exception e) {
                    log.warn("⚠️ Failed to analyze {}/{}: {}", profile.getGithubUsername(), repo.getRepoName(), e.getMessage());
                }
            }

            githubProfileRepo.save(profile);
            log.info("🎯 Completed structure analysis for {}", profile.getGithubUsername());
        });
    }

    private boolean fileExists(GithubRepoDto r, String path) {
        return githubApiClient.fileExists(r, path);
    }

    private boolean dirExists(GithubRepoDto r, String path) {
        return githubApiClient.dirExists(r, path);
    }
}