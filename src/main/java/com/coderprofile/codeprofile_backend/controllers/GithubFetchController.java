package com.coderprofile.codeprofile_backend.controllers;

import com.coderprofile.codeprofile_backend.DTO.*;
import com.coderprofile.codeprofile_backend.models.GithubProfile;
import com.coderprofile.codeprofile_backend.repository.GithubProfileRepository;
import com.coderprofile.codeprofile_backend.security.JwtAuthenticationFilter;
import com.coderprofile.codeprofile_backend.service.GithubFetchService;
import com.coderprofile.codeprofile_backend.service.ProfileCombinationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/github")
@RequiredArgsConstructor
public class GithubFetchController {

    private final GithubFetchService githubFetchService;
    private final GithubProfileRepository githubProfileRepository;
    private final ProfileCombinationService profileCombinationService;
    @PostMapping("/fetch")
    public ResponseEntity<GithubFetchApiResponse> fetch(@RequestBody GithubFetchRequest request,
                                                        @AuthenticationPrincipal JwtAuthenticationFilter.AuthUser authUser) {

        String userId = authUser.id();

        try {
            githubFetchService.fetchAndSave(
                    request.getGithubUsername(),
                    userId,
                    request.getProfileName(),
                    request.isMakePrimary());

            // Get the updated profile with structure analysis
            GithubProfile profile = githubProfileRepository
                    .findByUserIdAndGithubUsername(userId, request.getGithubUsername())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

            GithubFetchApiResponse response = new GithubFetchApiResponse(
                    true,
                    "GitHub profile fetched successfully. Structure analysis in progress.",
                    createProfileSummary(profile)
            );

            return ResponseEntity.accepted().body(response);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new GithubFetchApiResponse(false, "Failed to fetch GitHub profile: " + e.getMessage(), null));
        }
    }

    @GetMapping("/raw-stats")
    public ResponseEntity<GithubRawStatsResponse> getRawStats(
            @RequestParam String githubUsername) {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userId = ((JwtAuthenticationFilter.AuthUser) authentication.getPrincipal()).id();

        GithubProfile profile = githubProfileRepository
                .findByUserIdAndGithubUsername(userId, githubUsername)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        GithubRawStatsResponse response = mapToRawStatsResponse(profile);

        // 🆕 ADD: Structure analysis summary
        response.setStructureAnalysisSummary(createStructureSummary(profile));

        return ResponseEntity.ok(response);
    }

    @GetMapping("/debug-raw")
    public ResponseEntity<GithubProfile> getDebugRawProfile(
            @RequestParam String githubUsername) {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userId = ((JwtAuthenticationFilter.AuthUser) authentication.getPrincipal()).id();

        return ResponseEntity.ok(
                githubProfileRepository
                        .findByUserIdAndGithubUsername(userId, githubUsername)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND))
        );
    }

    // 🆕 NEW: Quick structure status check
    @GetMapping("/structure-summary")
    public ResponseEntity<StructureSummary> getStructureSummary(
            @RequestParam String githubUsername) {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userId = ((JwtAuthenticationFilter.AuthUser) authentication.getPrincipal()).id();

        GithubProfile profile = githubProfileRepository
                .findByUserIdAndGithubUsername(userId, githubUsername)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        return ResponseEntity.ok(createStructureSummary(profile));
    }

    // ========== HELPER METHODS ==========

    private ProfileSummary createProfileSummary(GithubProfile profile) {
        ProfileSummary summary = new ProfileSummary();
        summary.setGithubUsername(profile.getGithubUsername());
        summary.setProfileName(profile.getProfileName());
        summary.setPublicRepoCount(profile.getPublicRepoCount());
        summary.setFollowerCount(profile.getFollowerCount());
        summary.setTotalStars(profile.getTotalStars());
        summary.setLastSyncedAt(profile.getLastSyncedAt());
        summary.setStructureAnalysis(createStructureSummary(profile));
        return summary;
    }

    private StructureSummary createStructureSummary(GithubProfile profile) {
        StructureSummary summary = new StructureSummary();

        if (profile.getRepos() != null) {
            List<GithubProfile.RepoPrompt> analyzedRepos = profile.getRepos().stream()
                    .filter(repo -> repo.getRepositoryStructure() != null)
                    .collect(Collectors.toList());

            summary.setTotalRepos(profile.getRepos().size());
            summary.setAnalyzedRepos(analyzedRepos.size());
            summary.setAnalysisComplete(analyzedRepos.size() >= Math.min(profile.getRepos().size(), 10));

            // Calculate average structure quality
            double avgQuality = analyzedRepos.stream()
                    .mapToDouble(repo -> repo.getRepositoryStructure().getStructureQualityScore())
                    .average()
                    .orElse(0.0);
            summary.setAverageStructureQuality(avgQuality);

            // Find dominant architecture
            Map<String, Long> architectureCounts = analyzedRepos.stream()
                    .collect(Collectors.groupingBy(
                            repo -> repo.getRepositoryStructure().getPrimaryArchitecture(),
                            Collectors.counting()
                    ));

            if (!architectureCounts.isEmpty()) {
                String dominantArch = architectureCounts.entrySet().stream()
                        .max(Map.Entry.comparingByValue())
                        .get().getKey();
                summary.setDominantArchitecture(dominantArch);
            }

            summary.setLastAnalysisTime(LocalDateTime.now());
        }

        return summary;
    }

    private GithubRawStatsResponse mapToRawStatsResponse(GithubProfile profile) {
        GithubRawStatsResponse response = new GithubRawStatsResponse();

        // Basic profile info
        response.setGithubUsername(profile.getGithubUsername());
        response.setPublicRepoCount(profile.getPublicRepoCount());
        response.setFollowerCount(profile.getFollowerCount());
        response.setTotalStars(profile.getTotalStars());
        response.setLastYearCommits(profile.getLastYearCommits());
        response.setPrimaryLanguage(profile.getPrimaryLanguage());
        response.setPrimaryLanguagePct(profile.getPrimaryLanguagePct());
        response.setLastSyncedAt(profile.getLastSyncedAt());

        // Repository details
        if (profile.getRepos() != null) {
            List<RepoDto> repoDtos = profile.getRepos().stream()
                    .map(repo -> {
                        RepoDto repoDto = new RepoDto();
                        repoDto.setRepoName(repo.getRepoName());
                        repoDto.setPrimaryLanguage(repo.getPrimaryLanguage());
                        repoDto.setStarCount(repo.getStarCount());
                        repoDto.setForkCount(repo.getForkCount());
                        repoDto.setCommitCount30d(repo.getCommitCount30d());
                        repoDto.setTotalCommits(repo.getTotalCommits());
                        repoDto.setHasReadme(repo.getHasReadme());
                        repoDto.setHasTests(repo.getHasTests());
                        repoDto.setHasDockerfile(repo.getHasDockerfile());
                        repoDto.setHasCi(repo.getHasCi());
                        repoDto.setRepoSizeKb(repo.getRepoSizeKb());
                        repoDto.setTopics(repo.getTopics());

                        // 🆕 ADD: Structure analysis data
                        if (repo.getRepositoryStructure() != null) {
                            repoDto.setRepositoryStructure(repo.getRepositoryStructure());
                            repoDto.setArchitectureScore(repo.getArchitectureScore());
                            repoDto.setCodeOrganizationScore(repo.getCodeOrganizationScore());
                            repoDto.setTestingSetupScore(repo.getTestingSetupScore());
                            repoDto.setDetectedPatterns(repo.getDetectedPatterns());
                        }

                        return repoDto;
                    })
                    .collect(Collectors.toList());
            response.setRepos(repoDtos);
        }

        return response;
    }
}