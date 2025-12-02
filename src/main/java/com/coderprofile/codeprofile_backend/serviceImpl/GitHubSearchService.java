package com.coderprofile.codeprofile_backend.serviceImpl;

import com.coderprofile.codeprofile_backend.DTO.GitHubSearchResultDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class GitHubSearchService {

    @Value("${github.token:}")
    private String githubToken;

    private final RestTemplate restTemplate = buildTimeoutRestTemplate();

    private static final String GITHUB_API_BASE = "https://api.github.com";
    private static final int MAX_RESULTS_PER_PAGE = 30;
    private static final int DEFAULT_MAX_QUERIES = 10;

    // Cache (5-minute TTL)
    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();

    // Domain synonyms
    private static final Map<String, List<String>> DOMAIN_KEYWORDS = Map.of(
            "healthcare", List.of("health", "medical", "patient", "healthcare"),
            "education", List.of("education", "learning", "school", "elearning", "edu"),
            "devops", List.of("devops", "ci", "cd", "pipeline", "infrastructure"),
            "web", List.of("web", "frontend", "website", "http"),
            "iot", List.of("iot", "embedded", "edge")
    );

    private static RestTemplate buildTimeoutRestTemplate() {
        var factory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(4000); // 4s connect timeout
        factory.setReadTimeout(4000);    // 4s read timeout

        var rt = new RestTemplate();
        rt.setRequestFactory(factory);
        return rt;
    }



    // -----------------------------------------------------
    //   PUBLIC API
    // -----------------------------------------------------
    public List<GitHubSearchResultDto> searchOpenSourceProjects(
            List<String> domains,
            List<String> languages,
            String skillLevel,
            int maxResults
    ) {
        log.info("🔍 Searching GitHub projects - Domains={}, Lang={}, Level={}",
                domains, languages, skillLevel);

        if (domains == null || domains.isEmpty()) domains = List.of("web");
        if (languages == null || languages.isEmpty()) {
            languages = List.of("javascript", "python", "java");
        }


        int maxQueries = Math.min(
                DEFAULT_MAX_QUERIES,
                Math.max(1, domains.size() * Math.max(1, languages.size()))
        );

        List<String> queries = buildQueries(domains, languages, skillLevel, maxQueries);
        List<GitHubSearchResultDto> all = new ArrayList<>();

        for (String q : queries) {
            if (all.size() >= maxResults) break;

            int perPage = Math.min(MAX_RESULTS_PER_PAGE, maxResults - all.size());
            String cacheKey = q + "::" + perPage;

            List<GitHubSearchResultDto> cached = getCache(cacheKey);
            if (cached != null) {
                all.addAll(cached);
                continue;
            }

            List<GitHubSearchResultDto> fresh = executeQueryWithRetry(q, perPage);
            if (!fresh.isEmpty()) saveCache(cacheKey, fresh);
            all.addAll(fresh);

            sleep(250);
        }

        return all.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.collectingAndThen(
                        Collectors.toMap(GitHubSearchResultDto::getFullName,
                                Function.identity(),
                                (a, b) -> a),
                        m -> m.values().stream().limit(maxResults).toList()
                ));
    }

    // -----------------------------------------------------
    //   QUERY BUILDING
    // -----------------------------------------------------
    private List<String> buildQueries(List<String> domains, List<String> languages, String skill, int maxQueries) {

        String stars = starsFor(skill);
        String issues = issuesFor(skill);

        List<String> out = new ArrayList<>();

        for (String domain : domains) {

            List<String> words = DOMAIN_KEYWORDS.getOrDefault(domain.toLowerCase(), List.of(domain));
            String keywordExpr = "(" + String.join("+OR+", words) + ")";

            List<String> bases = List.of(
                    "topic:" + domain.toLowerCase(),
                    keywordExpr
            );

            List<String> langs = languages.isEmpty() ? List.of("") : languages;

            for (String base : bases) {
                for (String lang : langs) {

                    StringBuilder q = new StringBuilder(base);

                    if (!lang.isBlank()) q.append("+language:").append(lang);
                    if (!stars.isBlank()) q.append("+").append(stars);
                    if (!issues.isBlank()) q.append("+").append(issues);
                    if (base.startsWith("(")) q.append("+in:description+in:readme");

                    q.append("+archived:false");

                    out.add(q.toString());

                    if (out.size() >= maxQueries) return out;
                }
            }
        }

        return out;
    }

    // -----------------------------------------------------
    //   EXECUTION + RETRY
    // -----------------------------------------------------
    private List<GitHubSearchResultDto> executeQueryWithRetry(String q, int perPage) {

        int attempts = 0;
        int max = 3;
        long backoff = 1000;

        while (attempts++ < max) {
            try {
                return executeQuery(q, perPage);
            } catch (RateLimitException ex) {
                log.warn("⏳ Rate-limit hit ({}). Retry {}/{}", ex.getMessage(), attempts, max);
                sleep(backoff);
                backoff *= 2;
            } catch (Exception e) {
                log.warn("❌ Query failed '{}': {}", q, e.getMessage());
                return List.of();
            }
        }

        return List.of();
    }

    private List<GitHubSearchResultDto> executeQuery(String query, int perPage) {

        // DO NOT ENCODE > or <   →  GitHub rejects encoded versions
        String url = GITHUB_API_BASE + "/search/repositories"
                + "?q=" + query
                + "&sort=stars"
                + "&order=desc"
                + "&per_page=" + perPage;

        HttpEntity<String> req = buildHeaders();

        ResponseEntity<Map> res = restTemplate.exchange(url, HttpMethod.GET, req, Map.class);

        // Rate-limit handling
        if (res.getStatusCode() == HttpStatus.FORBIDDEN) {
            String msg = String.valueOf(res.getBody().get("message"));
            if (msg.toLowerCase().contains("rate") || msg.toLowerCase().contains("abuse")) {
                throw new RateLimitException(msg);
            }
        }

        if (res.getStatusCode() != HttpStatus.OK || res.getBody() == null)
            return List.of();

        List<Map<String, Object>> items =
                (List<Map<String, Object>>) res.getBody().get("items");

        if (items == null) return List.of();

        return items.stream()
                .map(this::mapToDto)
                .filter(Objects::nonNull)
                .toList();
    }

    // -----------------------------------------------------
    //   MAPPING
    // -----------------------------------------------------
    private GitHubSearchResultDto mapToDto(Map<String, Object> item) {
        try {
            GitHubSearchResultDto dto = new GitHubSearchResultDto();

            dto.setName((String) item.get("name"));
            dto.setFullName((String) item.get("full_name"));
            dto.setHtmlUrl((String) item.get("html_url"));
            dto.setDescription((String) item.get("description"));
            dto.setLanguage((String) item.get("language"));

            dto.setStargazersCount(num(item.get("stargazers_count")));
            dto.setForksCount(num(item.get("forks_count")));
            dto.setOpenIssuesCount(num(item.get("open_issues_count")));

            dto.setTopics((List<String>) item.getOrDefault("topics", List.of()));

            Map<String, Object> owner = (Map<String, Object>) item.get("owner");
            dto.setOwnerLogin(owner == null ? null : (String) owner.get("login"));

            dto.setUpdatedAt(parse((String) item.get("updated_at")));
            dto.setPushedAt(parse((String) item.get("pushed_at")));

            return dto;
        } catch (Exception e) {
            log.debug("❌ Failed to map GitHub item: {}", e.getMessage());
            return null;
        }
    }

    // -----------------------------------------------------
    //   HELPERS
    // -----------------------------------------------------
    private int num(Object o) {
        return (o instanceof Number n) ? n.intValue() : 0;
    }

    private LocalDateTime parse(String iso) {
        try {
            return iso == null ? null :
                    LocalDateTime.ofInstant(Instant.parse(iso), ZoneOffset.UTC);
        } catch (Exception e) {
            return null;
        }
    }

    private HttpEntity<String> buildHeaders() {
        var headers = new HttpHeaders();
        headers.set("User-Agent", "CodeProfile-Backend");
        headers.set("Accept", "application/vnd.github.mercy-preview+json");

        if (githubToken != null && !githubToken.isBlank()) {
            headers.set("Authorization", "Bearer " + githubToken.trim());
        }

        return new HttpEntity<>(headers);
    }

    private String starsFor(String level) {
        return switch (String.valueOf(level).toUpperCase()) {
            case "BEGINNER" -> "stars:>5";
            case "INTERMEDIATE" -> "stars:>20";
            case "ADVANCED", "EXPERT" -> "stars:>100";
            default -> "stars:>10";
        };
    }

    private String issuesFor(String level) {
        return switch (String.valueOf(level).toUpperCase()) {
            case "BEGINNER" -> "good-first-issues:>0";
            case "INTERMEDIATE" -> "help-wanted-issues:>0";
            case "ADVANCED", "EXPERT" -> "open_issues:>5";
            default -> "";
        };
    }

    private void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) { }
    }

    // -----------------------------------------------------
    //   CACHE ENTRY
    // -----------------------------------------------------
    private record CacheEntry(List<GitHubSearchResultDto> data, long createdAt) {}

    private void saveCache(String key, List<GitHubSearchResultDto> value) {
        cache.put(key, new CacheEntry(value, System.currentTimeMillis()));
    }

    private List<GitHubSearchResultDto> getCache(String key) {
        CacheEntry entry = cache.get(key);
        if (entry == null) return null;

        long age = System.currentTimeMillis() - entry.createdAt();
        if (age > 5 * 60_000) {  // 5 minutes
            cache.remove(key);
            return null;
        }
        return entry.data();
    }

    // Custom exception
    private static class RateLimitException extends RuntimeException {
        public RateLimitException(String msg) { super(msg); }
    }
}
