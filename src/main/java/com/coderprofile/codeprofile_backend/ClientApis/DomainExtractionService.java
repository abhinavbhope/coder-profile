package com.coderprofile.codeprofile_backend.ClientApis;

import com.coderprofile.codeprofile_backend.DTO.DomainExtractionResult;
import com.coderprofile.codeprofile_backend.ai.OpenRouterService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class DomainExtractionService {

    private final OpenRouterService openRouterService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Extract domains from GitHub repositories with comprehensive error handling
     */

    public DomainExtractionResult extractDomains(GithubSearchCriteria searchCriteria) {
        long startTime = System.currentTimeMillis();

        try {
            if (searchCriteria == null || searchCriteria.getRepositories() == null || searchCriteria.getRepositories().isEmpty()) {
                log.warn("⚠️ No repository data available for domain extraction");
                return DomainExtractionResult.error("No repository data available for analysis");
            }

            String prompt = buildDomainExtractionPrompt(searchCriteria);
            log.info("🧠 Starting domain extraction for {} repositories", searchCriteria.getRepositories().size());

            String response = openRouterService.generateText(prompt);
            log.debug("Domain Extraction AI Response: {}", response);

            List<String> domains = parseDomainResponse(response);

            long processingTime = System.currentTimeMillis() - startTime;
            log.info("✅ Domain extraction completed in {}ms. Domains found: {}", processingTime, domains);

            return DomainExtractionResult.success(domains, processingTime);

        } catch (Exception e) {
            log.error("❌ Domain extraction failed: {}", e.getMessage(), e);
            return DomainExtractionResult.error("Failed to extract domains: " + e.getMessage());
        }
    }
    /**
     * Rewritten prompt focusing on REAL patterns, avoiding forced domains.
     */
    private String buildDomainExtractionPrompt(GithubSearchCriteria criteria) {
        StringBuilder prompt = new StringBuilder();

        prompt.append("""
    YOUR TASK:
    Extract EXACT GitHub-friendly technical domains for matching open-source projects.
    
    ⚠️ CRITICAL RULES:
    - Extract ONLY domains supported by the user’s repository patterns.
    - Do NOT assume microservices, devops, or frameworks unless explicitly detected.
    - Prefer domains matching GitHub "topics".
    - Keep every domain lowercase + hyphenated.
    - Maximum 5 domains.
    
    RETURN EXACTLY THIS JSON STRUCTURE:
    {"domains": ["domain-1", "domain-2", "domain-3", "domain-4", "domain-5"]}
    
    ===========================================
    ANALYZE USER REPOSITORIES:
    -------------------------------------------
    """);

        Map<String, Integer> langCount = new HashMap<>();
        Map<String, Integer> keywordCount = new HashMap<>();

        Pattern mlFiles = Pattern.compile("\\.(ipynb|py)$");
        Pattern jsFiles = Pattern.compile("\\.(js|jsx|ts|tsx)$");

        for (RepoData repo : criteria.getRepositories()) {
            String repoName = repo.getRepoName().toLowerCase();

            prompt.append("\n📦 Repository: ").append(repo.getRepoName()).append("\n");
            prompt.append("Language: ").append(repo.getPrimaryLanguage()).append("\n");

            // Count languages
            if (repo.getPrimaryLanguage() != null) {
                langCount.merge(repo.getPrimaryLanguage().toLowerCase(), 1, Integer::sum);
            }

            // Keyword detection via repo name
            if (repoName.contains("ml") || repoName.contains("ai") || repoName.contains("notebook") || repoName.contains("model")) {
                keywordCount.merge("machine-learning", 1, Integer::sum);
            }
            if (repoName.contains("dapp") || repoName.contains("web3") || repoName.contains("blockchain")) {
                keywordCount.merge("blockchain-development", 1, Integer::sum);
            }
            if (repoName.contains("backend") || repoName.contains("api") || repoName.contains("service")) {
                keywordCount.merge("backend-development", 1, Integer::sum);
            }
            if (repoName.contains("frontend") || repoName.contains("ui") || repoName.contains("web")) {
                keywordCount.merge("frontend-development", 1, Integer::sum);
            }

            // Architecture detection
            if (repo.getDetectedPatterns() != null && !repo.getDetectedPatterns().isEmpty()) {
                prompt.append("Patterns: ").append(String.join(", ", repo.getDetectedPatterns())).append("\n");
            }

            prompt.append("---\n");
        }

        prompt.append("\n📊 SUMMARY FOR DOMAIN INFERENCE:\n");
        prompt.append("Languages: ").append(langCount).append("\n");
        prompt.append("Keywords: ").append(keywordCount).append("\n");

        prompt.append("""
    
    ===========================================
    DOMAIN DECISION RULES:
    -------------------------------------------
    IF MOST REPOS ARE JUPYTER/PYTHON → use domains:
    - "machine-learning"
    - "data-analysis"
    - "python-ml"

    IF REPOS USE JAVASCRIPT/REACT → add:
    - "javascript-frontend"
    - "node-js" (only if backend JS exists)

    IF JAVA + backend → add:
    - "java-backend"
    - "spring-framework" (ONLY if pom.xml or Spring detected)

    IF blockchain/DApp detected → add:
    - "blockchain-development"
    - "smart-contracts"

    ❌ DO NOT ADD:
    - "microservices-architecture"
    - "devops"
    - "cloud"
    - any generic domain

    ===========================================
    RETURN ONLY JSON IN THIS FORMAT:
    {"domains": ["a", "b", "c", "d", "e"]}
    """);

        return prompt.toString();
    }

    /**
     * Stronger and safer JSON extraction.
     */
    private List<String> parseDomainResponse(String response) {
        try {
            if (response == null || response.isBlank()) {
                throw new IllegalArgumentException("Empty response from AI");
            }

            String cleaned = response.replace("```json", "")
                    .replace("```", "")
                    .trim();

            Map<String, Object> map = objectMapper.readValue(cleaned, Map.class);

            List<String> aiDomains = (List<String>) map.get("domains");

            if (aiDomains == null || aiDomains.isEmpty()) {
                throw new IllegalArgumentException("No domains found in AI response");
            }

            // Clean domains
            List<String> cleanedDomains = new ArrayList<>();
            for (String domain : aiDomains) {
                if (domain == null) continue;

                String d = domain.toLowerCase()
                        .trim()
                        .replaceAll("\\s+", "-")
                        .replaceAll("[^a-z0-9\\-]", "");

                if (d.length() >= 3 && !isGenericDomain(d)) {
                    cleanedDomains.add(d);
                }
            }

            if (cleanedDomains.isEmpty()) {
                return getFallbackDomains();
            }

            return cleanedDomains;

        } catch (Exception e) {
            log.warn("⚠️ Failed to parse AI domain response: {} → Using fallback domains.", e.getMessage());
            return getFallbackDomains();
        }
    }
    private boolean isGenericDomain(String domain) {
        List<String> bad = List.of("software", "coding", "tech", "computer", "development", "web");
        for (String g : bad) {
            if (domain.equals(g) || domain.endsWith("-" + g)) return true;
        }
        return false;
    }

    private List<String> getFallbackDomains() {
        return List.of("machine-learning", "data-analysis", "javascript-frontend");
    }
}