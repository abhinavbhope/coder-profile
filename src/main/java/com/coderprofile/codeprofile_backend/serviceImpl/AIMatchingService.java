package com.coderprofile.codeprofile_backend.serviceImpl;

import com.coderprofile.codeprofile_backend.ClientApis.GithubSearchCriteria;
import com.coderprofile.codeprofile_backend.DTO.GitHubSearchResultDto;
import com.coderprofile.codeprofile_backend.ai.OpenRouterService;
import com.coderprofile.codeprofile_backend.models.LightweightProjectAnalysis;
import com.coderprofile.codeprofile_backend.models.ProjectRecommendation;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AIMatchingService {

    private final OpenRouterService openRouterService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final Map<String, List<String>> DOMAIN_SYNONYMS = new HashMap<>() {{
        put("machine-learning", new ArrayList<>(List.of("machine-learning", "ml", "ai", "artificial-intelligence", "deep-learning", "data-science")));
        put("data-analysis", new ArrayList<>(List.of("data-analysis", "data-science", "analytics", "data")));
        put("python-ml", new ArrayList<>(List.of("python", "python-ml", "jupyter-notebooks", "ipynb")));
        put("javascript-frontend", new ArrayList<>(List.of("javascript", "frontend", "react", "reactjs", "nextjs", "vue", "svelte", "web")));
        put("node-js", new ArrayList<>(List.of("node", "nodejs", "node-js", "express")));
        put("blockchain-development", new ArrayList<>(List.of("blockchain", "web3", "ethereum", "smart-contracts", "solidity", "dapp")));
        put("java-backend", new ArrayList<>(List.of("java", "spring", "spring-boot", "jvm")));
        put("spring-framework", new ArrayList<>(List.of("spring", "spring-boot", "spring-framework")));
    }};


    private static final Set<String> ALLOWED_ARCHITECTURES = Set.of(
            "mvc", "microservices", "component-based", "layered", "api-driven", "monolithic", "modular", "unknown"
    );

    // ====================================================================
    // PUBLIC — Generate Recommendations
    // ====================================================================
    public List<ProjectRecommendation> generateRecommendations(
            GithubSearchCriteria userProfile,
            List<GitHubSearchResultDto> searchResults,
            List<LightweightProjectAnalysis> analyses
    ) {

        log.info("🧠 Starting AI matching (LIGHTWEIGHT) for {} projects", analyses.size());

        List<ProjectRecommendation> results = new ArrayList<>();

        for (int i = 0; i < analyses.size(); i++) {
            try {
                LightweightProjectAnalysis analysis = analyses.get(i);
                GitHubSearchResultDto project = searchResults.get(i);

                ProjectRecommendation rec =
                        createPersonalizedRecommendation(userProfile, project, analysis);

                results.add(rec);

                // NOTE: removed Thread.sleep to avoid unnecessary synchronous delays.
                // If rate limiting is required, handle at the OpenRouterService or with async batching.

            } catch (Exception e) {
                log.error("❌ Matching failed at index {}: {}", i, e.getMessage(), e);
            }
        }

        return results;
    }

    // ====================================================================
    // SINGLE PROJECT MATCH
    // ====================================================================
    private ProjectRecommendation createPersonalizedRecommendation(
            GithubSearchCriteria userProfile,
            GitHubSearchResultDto project,
            LightweightProjectAnalysis analysis
    ) {
        String prompt = buildMatchingPrompt(userProfile, project, analysis);

        String safePrompt = compressPrompt(prompt);

        String aiResponse = openRouterService.generateText(safePrompt);

        Map<String, Object> parsed = parseAIResponse(aiResponse);

        return mapToRecommendation(project, analysis, parsed);
    }

    // ====================================================================
    // BUILD PROMPT
    // ====================================================================
    private String buildMatchingPrompt(
            GithubSearchCriteria userProfile,
            GitHubSearchResultDto project,
            LightweightProjectAnalysis analysis
    ) {

        StringBuilder prompt = new StringBuilder();

        // ===============================
        // INTRO
        // ===============================
        prompt.append("""
            You are an expert software architect helping match open-source projects to developers.
            Your task: Explain WHY this project matches the developer's specific technical expertise.

            USER'S TECHNICAL DOMAINS (Their Specializations):
            """);

        // User Domains
        if (userProfile.getPrimaryDomains() != null && !userProfile.getPrimaryDomains().isEmpty()) {
            for (String domain : userProfile.getPrimaryDomains()) {
                prompt.append("- ").append(domain).append("\n");
            }
        } else {
            prompt.append("- general-software-development\n");
        }

        // ===============================
        // USER DETAILS
        // ===============================
        prompt.append("\nUSER'S TECHNICAL DETAILS:\n");

        prompt.append("- Skill Level: ")
                .append(userProfile.getDerivedLevel() != null ? userProfile.getDerivedLevel() : "Intermediate")
                .append("\n");

        if (userProfile.getLanguages() != null && !userProfile.getLanguages().isEmpty()) {
            prompt.append("- Languages: ")
                    .append(String.join(", ", userProfile.getLanguages()))
                    .append("\n");
        }

        if (userProfile.getDetectedPatterns() != null && !userProfile.getDetectedPatterns().isEmpty()) {
            prompt.append("- Architecture Patterns: ")
                    .append(String.join(", ", userProfile.getDetectedPatterns()))
                    .append("\n");
        }

        // ===============================
        // PROJECT DETAILS
        // ===============================
        prompt.append("\nPROJECT TO EVALUATE:\n");

        prompt.append("- Name: ").append(project.getName()).append("\n");
        prompt.append("- Description: ")
                .append(project.getDescription() != null ? project.getDescription() : "No description")
                .append("\n");
        prompt.append("- Primary Language: ")
                .append(project.getLanguage() != null ? project.getLanguage() : "Unknown")
                .append("\n");

        if (project.getTopics() != null && !project.getTopics().isEmpty()) {
            prompt.append("- GitHub Topics: ")
                    .append(String.join(", ", project.getTopics()))
                    .append("\n");
        }

        // ===============================
        // REPO STRUCTURE (LIMITED)
        // ===============================
        prompt.append("\nREPOSITORY STRUCTURE (Key files/folders — limited to 20 lines):\n");

        if (analysis.getRawStructure() != null && !analysis.getRawStructure().isEmpty()) {

            int limit = Math.min(20, analysis.getRawStructure().size());

            for (int i = 0; i < limit; i++) {
                Map<String, Object> item = analysis.getRawStructure().get(i);

                String type = (String) item.getOrDefault("type", "file");
                String path = (String) item.getOrDefault("path", "unknown");

                prompt.append(type.equals("dir") ? "📁 " : "📄 ").append(path).append("\n");
            }

            if (analysis.getRawStructure().size() > limit) {
                prompt.append("... and ")
                        .append(analysis.getRawStructure().size() - limit)
                        .append(" more items\n");
            }

        } else {
            prompt.append("No structure data available\n");
        }

        // ===============================
        // ARCHITECTURE (from analysis)
        // ===============================
        if (analysis.getPrimaryArchitecture() != null) {
            prompt.append("\n📐 Project Architecture (analysis): ")
                    .append(analysis.getPrimaryArchitecture())
                    .append("\n");
        }

        if (analysis.getKeyComponents() != null && !analysis.getKeyComponents().isEmpty()) {
            prompt.append("🔧 Key Components: ")
                    .append(String.join(", ", analysis.getKeyComponents()))
                    .append("\n");
        }

        // ===============================
        // AI TASK INSTRUCTIONS (cleaned to avoid hallucination)
        // ===============================
        prompt.append("""
            
            YOUR TASK: Write a match reason and suggest contribution areas.

            MATCH REASON MUST:
            1. Reference the user's extracted domains (for example: "machine-learning", "javascript-frontend", "blockchain-development").
            2. Explain concisely why THIS project fits THEIR expertise (1-3 sentences).
            3. Mention specific technologies, file paths, or patterns both the user and the project share.
            4. Be factual and avoid inventing frameworks or architectures not present in the repo structure.

            CONTRIBUTION AREAS MUST:
            1. Be specific to THIS project's structure and files/folders.
            2. Match the user's skill level (user level provided above).
            3. Use actual file/folder names when possible.
            4. Provide 3-6 actionable contribution suggestions.

            ARCHITECTURE ANALYSIS:
            Choose ONE architecture type from a safe list (mvc, microservices, component-based, layered, api-driven, monolithic, modular) or return 'unknown' if uncertain.

            RETURN ONLY THIS JSON:
            {
              "matchReason": "2-3 sentences explaining the match",
              "contributionAreas": ["area1", "area2", "area3"],
              "architectureAI": "mvc|microservices|component-based|layered|api-driven|monolithic|modular|unknown",
              "keyComponentsAI": ["actual/path1", "actual/path2", "actual/path3"]
            }

            NOW ANALYZE AND RETURN JSON:
            """);

        return prompt.toString();
    }

    // ====================================================================
    // PARSE AI RESPONSE
    // ====================================================================
    @SuppressWarnings("unchecked")
    private Map<String, Object> parseAIResponse(String aiResponse) {
        try {
            if (aiResponse == null || aiResponse.isBlank()) {
                throw new RuntimeException("AI returned empty response");
            }

            String clean = aiResponse
                    .replace("```json", "")
                    .replace("```", "")
                    .trim();

            Map<String, Object> raw = objectMapper.readValue(clean, Map.class);

            Map<String, Object> safe = new HashMap<>();

            // matchReason
            Object mr = raw.get("matchReason");
            safe.put("matchReason", mr != null ? mr.toString() : "Matches your skills.");

            // contributionAreas
            Object ca = raw.get("contributionAreas");
            List<String> contributionAreas = new ArrayList<>();

            if (ca instanceof List) {
                ((List<?>) ca).forEach(item -> {
                    if (item != null) contributionAreas.add(item.toString());
                });
            } else if (ca instanceof String) {
                Arrays.stream(((String) ca).split("[\\n,;]"))
                        .map(String::trim)
                        .filter(x -> !x.isEmpty())
                        .forEach(contributionAreas::add);
            }

            if (contributionAreas.isEmpty()) {
                contributionAreas.addAll(List.of(
                        "Improve documentation",
                        "Fix bugs",
                        "Add tests"
                ));
            }

            safe.put("contributionAreas", contributionAreas);

            // architectureAI
            Object arch = raw.get("architectureAI");
            String archVal = arch != null ? arch.toString().toLowerCase().trim() : "unknown";
            archVal = sanitizeArchitecture(archVal);
            safe.put("architectureAI", archVal);

            // keyComponentsAI
            Object kc = raw.get("keyComponentsAI");
            List<String> keyComponents = new ArrayList<>();
            if (kc instanceof List) {
                ((List<?>) kc).forEach(item -> {
                    if (item != null) keyComponents.add(item.toString());
                });
            } else if (kc instanceof String) {
                Arrays.stream(((String) kc).split("[\\n,;]"))
                        .map(String::trim)
                        .filter(x -> !x.isEmpty())
                        .forEach(keyComponents::add);
            }

            safe.put("keyComponentsAI", keyComponents);

            return safe;

        } catch (Exception e) {
            log.warn("⚠ AI parsing failed. Using fallback minimal values. Error: {}", e.getMessage());
            return Map.of(
                    "matchReason", "Matches your general skills.",
                    "contributionAreas", List.of("Fix issues", "Improve documentation"),
                    "architectureAI", "unknown",
                    "keyComponentsAI", List.of()
            );
        }
    }


    // ====================================================================
    // MAP RECOMMENDATION MODEL
    // ====================================================================
    @SuppressWarnings("unchecked")
    private ProjectRecommendation mapToRecommendation(
            GitHubSearchResultDto project,
            LightweightProjectAnalysis analysis,
            Map<String, Object> data
    ) {
        ProjectRecommendation rec = new ProjectRecommendation();

        // Basic project info
        rec.setProjectName(project.getName());
        rec.setProjectUrl(project.getHtmlUrl());
        rec.setOwner(project.getOwnerLogin());
        rec.setDescription(project.getDescription());

        rec.setStars(project.getStargazersCount());
        rec.setForks(project.getForksCount());
        rec.setOpenIssues(project.getOpenIssuesCount());
        rec.setPrimaryLanguage(project.getLanguage());
        rec.setTopics(project.getTopics());

        // ---- AI MATCHING FIELDS ----
        rec.setMatchReason((String) data.getOrDefault("matchReason", "Matches your skills."));
        rec.setContributionAreas((List<String>) data.getOrDefault("contributionAreas", List.of("Improve documentation")));
        rec.setArchitectureAI((String) data.getOrDefault("architectureAI", "unknown"));
        rec.setKeyComponentsAI((List<String>) data.getOrDefault("keyComponentsAI", List.of()));

        // ---- LIGHTWEIGHT ANALYSIS FIELDS ----
        rec.setPrimaryArchitecture(analysis.getPrimaryArchitecture());
        rec.setKeyComponents(analysis.getKeyComponents());
        rec.setReadmeSummary(analysis.getReadmeSummary());
        rec.setRecentIssues(analysis.getRecentIssues());
        rec.setHasContributionGuidelines(analysis.getHasContributionGuidelines());

        // Raw GitHub structure
        rec.setRawStructure(analysis.getRawStructure());

        rec.setAnalyzedAt(LocalDateTime.now());
        rec.setLastUpdated(LocalDateTime.now());

        return rec;
    }


    // ====================================================================
    // RELEVANCE SCORE
    // ====================================================================
    public List<ProjectRecommendation> rankRecommendations(
            List<ProjectRecommendation> recs,
            GithubSearchCriteria user
    ) {
        return recs.stream()
                .sorted(Comparator.comparingInt(
                        (ProjectRecommendation r) -> calculateRelevanceScore(r, user)
                ).reversed())
                .collect(Collectors.toList());
    }



    private int calculateRelevanceScore(ProjectRecommendation rec, GithubSearchCriteria user) {
        int score = 0;

        // 1. Language match
        if (user.getLanguages() != null &&
                rec.getPrimaryLanguage() != null) {

            String repoLang = rec.getPrimaryLanguage().toLowerCase();

            boolean langMatch = user.getLanguages().stream()
                    .filter(Objects::nonNull)
                    .map(String::toLowerCase)
                    .anyMatch(l -> l.equals(repoLang) || repoLang.contains(l) || l.contains(repoLang));

            if (langMatch) score += 30;
        }

        // 2. Domain-topic match using synonyms (FIXED with AtomicInteger)
        if (rec.getTopics() != null &&
                user.getPrimaryDomains() != null &&
                !user.getPrimaryDomains().isEmpty()) {

            AtomicInteger matchCounter = new AtomicInteger(0);

            List<String> topicsLower = rec.getTopics().stream()
                    .filter(Objects::nonNull)
                    .map(String::toLowerCase)
                    .toList();

            user.getPrimaryDomains().stream()
                    .filter(Objects::nonNull)
                    .map(String::toLowerCase)
                    .forEach(domain -> {
                        List<String> synonyms = DOMAIN_SYNONYMS.getOrDefault(domain, List.of(domain));
                        synonyms.forEach(syn -> {
                            for (String topic : topicsLower) {
                                if (topic.equals(syn) || topic.contains(syn) || syn.contains(topic)) {
                                    matchCounter.incrementAndGet();
                                }
                            }
                        });
                    });

            score += matchCounter.get() * 20;
        }

        // 3. Activity score
        if (rec.getStars() != null && rec.getStars() > 100) score += 10;
        if (rec.getOpenIssues() != null && rec.getOpenIssues() > 0) score += 10;

        // 4. Architecture match
        if (rec.getArchitectureAI() != null &&
                user.getDetectedPatterns() != null &&
                !user.getDetectedPatterns().isEmpty()) {

            String arch = rec.getArchitectureAI().toLowerCase();

            boolean archMatch = user.getDetectedPatterns().stream()
                    .filter(Objects::nonNull)
                    .map(String::toLowerCase)
                    .anyMatch(arch::contains);

            if (archMatch) score += 10;
        }

        return score;
    }


    // ====================================================================
    // PROMPT COMPRESSION (fix for token overflow)
    // ====================================================================
    private String compressPrompt(String prompt) {
        if (prompt == null) return "";

        int maxLength = 6000;

        if (prompt.length() <= maxLength) {
            return prompt;
        }

        log.warn("⚠️ Prompt too long: {} chars → compressing", prompt.length());

        String head = prompt.substring(0, 3500);
        String tail = prompt.substring(prompt.length() - 2000);

        return head +
                "\n\n... [TRUNCATED FOR TOKEN SAFETY] ...\n\n" +
                tail;
    }

    // ====================================================================
    // Helpers
    // ====================================================================
    private String sanitizeArchitecture(String raw) {
        if (raw == null || raw.isBlank()) return "unknown";
        String cleaned = raw.toLowerCase().trim().replaceAll("[^a-z\\- ]", "");
        // normalize common variants
        if (cleaned.contains("mvc")) return "mvc";
        if (cleaned.contains("micro")) return "microservices";
        if (cleaned.contains("component")) return "component-based";
        if (cleaned.contains("layer")) return "layered";
        if (cleaned.contains("api")) return "api-driven";
        if (cleaned.contains("mono")) return "monolithic";
        if (cleaned.contains("modular")) return "modular";
        if (ALLOWED_ARCHITECTURES.contains(cleaned)) return cleaned;
        return "unknown";
    }
}
