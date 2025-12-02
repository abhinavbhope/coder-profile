package com.coderprofile.codeprofile_backend.serviceImpl;

import com.coderprofile.codeprofile_backend.ClientApis.DomainExtractionService;
import com.coderprofile.codeprofile_backend.ClientApis.GithubDataExtractionService;
import com.coderprofile.codeprofile_backend.ClientApis.GithubSearchCriteria;
import com.coderprofile.codeprofile_backend.DTO.DomainExtractionResult;
import com.coderprofile.codeprofile_backend.DTO.GitHubSearchResultDto;
import com.coderprofile.codeprofile_backend.models.LightweightProjectAnalysis;
import com.coderprofile.codeprofile_backend.models.OpenSourceContribution;
import com.coderprofile.codeprofile_backend.models.ProjectRecommendation;
import com.coderprofile.codeprofile_backend.repository.OpenSourceContributionRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OpenSourceRecommendationService {

    private final GithubDataExtractionService githubDataExtractionService;
    private final DomainExtractionService domainExtractionService;
    private final GitHubSearchService gitHubSearchService;
    private final ProjectAnalysisService projectAnalysisService;
    private final AIMatchingService aiMatchingService;
    private final OpenSourceContributionRepository openSourceContributionRepository;

    // -----------------------------------------------------------
    // STEP 1 — Create job
    // -----------------------------------------------------------
    public String createJob(String userId) {
        String jobId = UUID.randomUUID().toString();

        log.info("🆕 Creating recommendation job {} for user {}", jobId, userId);

        OpenSourceContribution job = new OpenSourceContribution();
        job.setUserId(userId);
        job.setJobId(jobId);
        job.setStatus("PENDING");
        job.setCreatedAt(LocalDateTime.now());
        job.setLastUpdated(LocalDateTime.now());

        openSourceContributionRepository.save(job);
        return jobId;
    }

    // -----------------------------------------------------------
    // STEP 2 — Run Async Pipeline
    // -----------------------------------------------------------
    @Async
    public CompletableFuture<Void> startAsyncRecommendationJob(String jobId, String userId, int maxRecommendations) {

        log.info("🚀 Starting async job {} for user {}", jobId, userId);

        try {
            updateStatus(jobId, "IN_PROGRESS", null);
            long start = System.currentTimeMillis();

            // STEP 1 — Extract GitHub profile
            GithubSearchCriteria profile = githubDataExtractionService.extractSearchCriteria(userId);
            updatePartial(jobId, "EXTRACTED_PROFILE");

            // STEP 2 — Extract Domains using AI
            DomainExtractionResult domainResult = domainExtractionService.extractDomains(profile);
            if (!domainResult.isSuccess())
                throw new RuntimeException(domainResult.getMessage());

            updatePartial(jobId, "DOMAINS_EXTRACTED", domainResult.getDomains());

            // STEP 3 — GitHub Search
            List<GitHubSearchResultDto> candidates = gitHubSearchService.searchOpenSourceProjects(
                    domainResult.getDomains(),
                    profile.getLanguages(),
                    profile.getDerivedLevel(),
                    maxRecommendations * 2
            );

            if (candidates.isEmpty())
                throw new RuntimeException("No matching open source projects found.");

            updatePartial(jobId, "SEARCH_COMPLETED");

            // STEP 4 — Lightweight Analysis
            List<LightweightProjectAnalysis> analyses =
                    projectAnalysisService.analyzeProjectsLightweight(candidates, 3);

            updatePartial(jobId, "ANALYZED_PROJECTS");

            // STEP 5 — AI Matching
            List<ProjectRecommendation> recs =
                    aiMatchingService.generateRecommendations(profile, candidates, analyses);

            List<ProjectRecommendation> finalRanked = aiMatchingService
                    .rankRecommendations(recs, profile)
                    .stream()
                    .limit(maxRecommendations)
                    .toList();

            // STEP 6 — Save with MERGE
            saveSuccess(jobId, userId, profile, domainResult.getDomains(), finalRanked);

            log.info("🎉 Job {} completed in {}ms", jobId, System.currentTimeMillis() - start);

        } catch (Exception e) {
            log.error("❌ Job {} failed: {}", jobId, e.getMessage());
            updateStatus(jobId, "FAILED", e.getMessage());
        }

        return CompletableFuture.completedFuture(null);
    }

    // -----------------------------------------------------------
    private void updateStatus(String jobId, String status, String error) {
        openSourceContributionRepository.findByJobId(jobId).ifPresent(job -> {
            job.setStatus(status);
            job.setErrorMessage(error);
            job.setLastUpdated(LocalDateTime.now());
            openSourceContributionRepository.save(job);
        });
    }

    private void updatePartial(String jobId, String status) {
        updatePartial(jobId, status, null);
    }

    private void updatePartial(String jobId, String status, Object payload) {
        openSourceContributionRepository.findByJobId(jobId).ifPresent(job -> {
            job.setStatus(status);
            job.setLastUpdated(LocalDateTime.now());

            if (payload instanceof List<?> list && list.stream().allMatch(x -> x instanceof String)) {
                job.setPrimaryDomains((List<String>) list);
            }

            openSourceContributionRepository.save(job);
        });
    }

    // -----------------------------------------------------------
    // SAVE SUCCESS + MERGE LOGIC (FULLY UPDATED)
    // -----------------------------------------------------------
    private void saveSuccess(
            String jobId,
            String userId,
            GithubSearchCriteria profile,
            List<String> domains,
            List<ProjectRecommendation> newRecs
    ) {
        openSourceContributionRepository.findByJobId(jobId).ifPresent(job -> {

            job.setUserId(userId);
            job.setPrimaryDomains(domains);
            job.setTechStack(profile.getLanguages());
            job.setArchitecturePatterns(profile.getDetectedPatterns());
            job.setSkillLevel(profile.getDerivedLevel());

            // -----------------------------------------
            // MERGE OLD + NEW RECOMMENDATIONS
            // -----------------------------------------
            List<ProjectRecommendation> merged = new ArrayList<>();

            List<OpenSourceContribution> allUserDocs =
                    openSourceContributionRepository.findAllByUserId(userId);

            // Add previous saved recommendations
            for (OpenSourceContribution prev : allUserDocs) {
                if (prev.getRecommendations() != null)
                    merged.addAll(prev.getRecommendations());
            }

            // Remove duplicates using project URL
            Set<String> existingUrls = merged.stream()
                    .map(ProjectRecommendation::getProjectUrl)
                    .collect(Collectors.toSet());

            for (ProjectRecommendation rec : newRecs) {
                if (!existingUrls.contains(rec.getProjectUrl())) {
                    merged.add(rec);
                }
            }

            job.setRecommendations(merged);

            job.setStatus("COMPLETED");
            job.setGeneratedAt(LocalDateTime.now());
            job.setLastUpdated(LocalDateTime.now());

            openSourceContributionRepository.save(job);
        });
    }

    // -----------------------------------------------------------
    public OpenSourceContribution getJobStatus(String jobId) {
        return openSourceContributionRepository.findByJobId(jobId)
                .orElseThrow(() -> new RuntimeException("Job not found: " + jobId));
    }

    // -----------------------------------------------------------
    public void deleteRecommendations(String userId) {
        try {
            List<OpenSourceContribution> all = openSourceContributionRepository.findAllByUserId(userId);
            openSourceContributionRepository.deleteAll(all);

            log.info("🗑 Deleted {} recommendations for user {}", all.size(), userId);

        } catch (Exception e) {
            log.error("❌ Error deleting: {}", e.getMessage());
            throw new RuntimeException("Failed to delete recommendations: " + e.getMessage());
        }
    }

    // -----------------------------------------------------------
    public OpenSourceContribution getSavedRecommendations(String userId) {
        try {
            List<OpenSourceContribution> all = openSourceContributionRepository.findAllByUserId(userId);

            if (all.isEmpty()) return null;

            return all.stream()
                    .filter(a -> "COMPLETED".equals(a.getStatus()))
                    .max(Comparator.comparing(o ->
                            Optional.ofNullable(o.getGeneratedAt()).orElse(o.getCreatedAt())
                    ))
                    .orElse(all.get(0));

        } catch (Exception e) {
            log.error("❌ Error fetching saved recommendations: {}", e.getMessage());
            return null;
        }
    }
}
