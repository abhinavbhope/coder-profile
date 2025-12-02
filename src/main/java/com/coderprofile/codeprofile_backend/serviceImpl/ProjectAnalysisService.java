package com.coderprofile.codeprofile_backend.serviceImpl;

import com.coderprofile.codeprofile_backend.ClientApis.GitHubStructureService;
import com.coderprofile.codeprofile_backend.DTO.GitHubSearchResultDto;
import com.coderprofile.codeprofile_backend.models.LightweightProjectAnalysis;
import com.coderprofile.codeprofile_backend.models.ProjectAnalysis;
import com.coderprofile.codeprofile_backend.models.RepositoryStructureSummary;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectAnalysisService {

    private final GitHubStructureService gitHubStructureService;

    // -----------------------------------------
    // FULL ANALYSIS (legacy — untouched)
    // -----------------------------------------
    public List<ProjectAnalysis> analyzeProjects(
            List<GitHubSearchResultDto> searchResults,
            int maxConcurrent
    ) {
        log.info("🔬 Starting full analysis for {} projects", searchResults.size());

        List<CompletableFuture<ProjectAnalysis>> futures = new ArrayList<>();

        for (int i = 0; i < searchResults.size(); i++) {

            GitHubSearchResultDto project = searchResults.get(i);

            if (i > 0 && i % maxConcurrent == 0) {
                try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
            }

            futures.add(
                    CompletableFuture.supplyAsync(() -> analyzeSingleProject(project))
            );
        }

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        return futures.stream()
                .map(CompletableFuture::join)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    // 👍 keep your existing implementation untouched.
    public ProjectAnalysis analyzeSingleProject(GitHubSearchResultDto project) {
        return null;
    }


    // ----------------------------------------------------
    // LIGHTWEIGHT ANALYSIS — USED FOR RECOMMENDATIONS
    // ----------------------------------------------------
    public List<LightweightProjectAnalysis> analyzeProjectsLightweight(
            List<GitHubSearchResultDto> searchResults,
            int maxConcurrent
    ) {
        log.info("⚡ Starting LIGHTWEIGHT analysis for {} projects", searchResults.size());

        List<CompletableFuture<LightweightProjectAnalysis>> futures = new ArrayList<>();

        for (int i = 0; i < searchResults.size(); i++) {

            GitHubSearchResultDto project = searchResults.get(i);

            if (i > 0 && i % maxConcurrent == 0) {
                try { Thread.sleep(500); } catch (Exception ignored) {}
            }

            futures.add(
                    CompletableFuture.supplyAsync(() -> analyzeSingleProjectLightweight(project))
            );
        }

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        return futures.stream()
                .map(CompletableFuture::join)
                .filter(Objects::nonNull)
                .toList();
    }



    // ----------------------------------------------------
    // SINGLE PROJECT — LIGHTWEIGHT
    // ----------------------------------------------------
    public LightweightProjectAnalysis analyzeSingleProjectLightweight(
            GitHubSearchResultDto project
    ) {
        long start = System.currentTimeMillis();
        String owner = project.getOwnerLogin();
        String repo = project.getName();

        log.info("🔍 LW analyzing: {}/{}", owner, repo);

        try {
            LightweightProjectAnalysis analysis = new LightweightProjectAnalysis();

            // --------------------------------------
            // (1) Basic info — from GitHub search API
            // --------------------------------------
            analysis.setPrimaryLanguage(project.getLanguage());
            analysis.setStars(project.getStargazersCount());
            analysis.setForks(project.getForksCount());
            analysis.setOpenIssues(project.getOpenIssuesCount());
            analysis.setTopics(project.getTopics());

            // --------------------------------------
            // (2) STRUCTURE — only *one* GitHub call
            // --------------------------------------
            RepositoryStructureSummary summary =
                    gitHubStructureService.analyzeRepositoryStructureLightweight(owner, repo);

            // ✔ minimal clean structure for AI (name, path, type ONLY)
            analysis.setRawStructure(summary.getRawStructure());

            // ✔ lightweight fields for UI
            analysis.setPrimaryArchitecture(summary.getPrimaryArchitecture());
            analysis.setKeyComponents(summary.getKeyComponents());


            // --------------------------------------
            // (3) README (fallback: description)
            // --------------------------------------
            String desc = project.getDescription();
            analysis.setReadmeSummary(
                    (desc != null && !desc.isBlank())
                            ? desc
                            : "No README or description available."
            );

            // --------------------------------------
            // (4) Recent issues → skipped
            // --------------------------------------
            analysis.setRecentIssues(List.of());

            // --------------------------------------
            // (5) Contribution guideline inference
            // --------------------------------------
            boolean hasContrib =
                    project.getTopics().stream().anyMatch(t ->
                            t.equalsIgnoreCase("documentation") ||
                                    t.equalsIgnoreCase("contributing") ||
                                    t.equalsIgnoreCase("help-wanted") ||
                                    t.equalsIgnoreCase("good-first-issue") ||
                                    t.equalsIgnoreCase("community")
                    );

            analysis.setHasContributionGuidelines(hasContrib);

            // --------------------------------------
            // (6) Last commit (GitHub search API)
            // --------------------------------------
            analysis.setLastCommit(project.getPushedAt());


            // --------------------------------------
            // (7) Metadata
            // --------------------------------------
            analysis.setAnalyzedAt(LocalDateTime.now());

            log.info("⚡ LW done in {}ms for {}/{}",
                    System.currentTimeMillis() - start, owner, repo);

            return analysis;

        } catch (Exception e) {
            log.error("❌ LW analysis FAIL {}/{}: {}", owner, repo, e.getMessage());
            return null;
        }
    }

}
