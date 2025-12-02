package com.coderprofile.codeprofile_backend.ClientApis;

import com.coderprofile.codeprofile_backend.DTO.GithubFetchResponseDto;
import com.coderprofile.codeprofile_backend.DTO.GithubRepoDto;
import com.coderprofile.codeprofile_backend.DTO.GithubUserDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
@RequiredArgsConstructor
public class GithubApiClient {

    private final RestTemplate restTemplate = new RestTemplate();
    private static final String BASE = "https://api.github.com";

    @Value("${github.token:}") // inject from application.properties or env
    private String githubToken;

    /** Fetch GitHub user + top N starred repositories and enrich them. */
    public GithubFetchResponseDto fetchUserAndRepos(String username) {
        GithubUserDto user = fetchUser(username);
        List<GithubRepoDto> repos = fetchTopRepos(username, 15);
        log.info("🔍 Fetched user: {} | Repos: {}", user, repos);
        enrichRepoDetails(repos);
        return new GithubFetchResponseDto(user, repos);
    }

    /* ----------------- INTERNAL HELPERS ----------------- */

    private GithubUserDto fetchUser(String username) {
        String url = BASE + "/users/" + username;
        try {
            ResponseEntity<GithubUserDto> response = restTemplate.exchange(
                    url, HttpMethod.GET, new HttpEntity<>(buildHeaders()), GithubUserDto.class
            );
            GithubUserDto user = response.getBody();
            log.debug("Fetched GitHub user: {}", user);
            return user != null ? user : new GithubUserDto();
        } catch (Exception e) {
            log.error("Failed to fetch GitHub user {}: {}", username, e.getMessage());
            return new GithubUserDto(); // Return empty DTO instead of null
        }
    }

    private List<GithubRepoDto> fetchTopRepos(String username, int limit) {
        String url = BASE + "/users/" + username + "/repos?per_page=" + limit + "&sort=stars";
        try {
            ResponseEntity<List<GithubRepoDto>> resp = restTemplate.exchange(
                    url, HttpMethod.GET, new HttpEntity<>(buildHeaders()),
                    new ParameterizedTypeReference<>() {}
            );
            List<GithubRepoDto> repos = resp.getBody();
            log.debug("Fetched {} repos for user {}", repos == null ? 0 : repos.size(), username);
            return repos != null ? repos : List.of();
        } catch (Exception e) {
            log.error("Failed to fetch repos for {}: {}", username, e.getMessage());
            return List.of();
        }
    }

    private void enrichRepoDetails(List<GithubRepoDto> repos) {
        if (repos.isEmpty()) return;

        log.debug("Starting enrichment for {} repos", repos.size());

        repos.parallelStream().forEach(repo -> {
            try {
                if (repo.getFullName() == null || repo.getFullName().isBlank()) {
                    log.warn("Skipping repo {} — fullName missing", repo.getName());
                    return;
                }

                // 1️⃣ Languages
                try {
                    String langUrl = BASE + "/repos/" + repo.getFullName() + "/languages";
                    Map<String, Object> langs = restTemplate.exchange(
                            langUrl, HttpMethod.GET, new HttpEntity<>(buildHeaders()), Map.class
                    ).getBody();
                    Map<String, Long> languages = new HashMap<>();
                    if (langs != null) {
                        langs.forEach((k, v) -> {
                            if (v instanceof Integer) {
                                languages.put(k, ((Integer) v).longValue());
                            } else if (v instanceof Long) {
                                languages.put(k, (Long) v);
                            } else if (v instanceof Number) {
                                languages.put(k, ((Number) v).longValue()); // ✅ Add this fallback
                            }
                        });
                    }
                    repo.setLanguages(languages);
                    log.debug("Repo {} languages: {}", repo.getName(), languages);
                } catch (Exception e) {
                    log.debug("Could not fetch languages for {}: {}", repo.getFullName(), e.getMessage());
                    repo.setLanguages(Map.of());
                }

                // 2️⃣ Topics
                try {
                    String topicsUrl = BASE + "/repos/" + repo.getFullName() + "/topics";
                    ResponseEntity<Map> topicsResponse = restTemplate.exchange(
                            topicsUrl, HttpMethod.GET, new HttpEntity<>(buildHeaders()), Map.class
                    );
                    if (topicsResponse.getBody() != null) {
                        List<String> topics = (List<String>) topicsResponse.getBody().get("names");
                        repo.setTopics(topics != null ? topics : List.of());
                    }
                } catch (Exception e) {
                    log.debug("No topics found for repo {}: {}", repo.getFullName(), e.getMessage());
                    repo.setTopics(List.of());
                }

                // 3️⃣ Commits last 30 days
                try {
                    String since = LocalDateTime.now().minusDays(30).format(DateTimeFormatter.ISO_DATE_TIME);
                    String commitUrl = BASE + "/repos/" + repo.getFullName() + "/commits?since=" + since + "&per_page=100";
                    ResponseEntity<List<Object>> commitsResp = restTemplate.exchange(
                            commitUrl, HttpMethod.GET, new HttpEntity<>(buildHeaders()),
                            new ParameterizedTypeReference<>() {}
                    );
                    repo.setCommitCount30d(commitsResp.getBody() != null ? commitsResp.getBody().size() : 0);
                } catch (Exception e) {
                    log.debug("Could not fetch 30-day commits for {}: {}", repo.getFullName(), e.getMessage());
                    repo.setCommitCount30d(0);
                }

                // 4️⃣ Total commits via contributors
                try {
                    String contributorsUrl = BASE + "/repos/" + repo.getFullName() + "/contributors";
                    ResponseEntity<List<Map<String, Object>>> resp = restTemplate.exchange(
                            contributorsUrl, HttpMethod.GET, new HttpEntity<>(buildHeaders()),
                            new ParameterizedTypeReference<>() {}
                    );
                    AtomicInteger total = new AtomicInteger();
                    if (resp.getBody() != null) {
                        resp.getBody().forEach(c -> {
                            Object contrib = c.get("contributions");
                            if (contrib instanceof Integer) total.addAndGet((Integer) contrib);
                            else if (contrib instanceof Long) total.addAndGet(((Long) contrib).intValue());
                        });
                    }
                    repo.setTotalCommits(total.get());
                } catch (Exception e) {
                    log.debug("Could not fetch total commits for {}: {}", repo.getFullName(), e.getMessage());
                    repo.setTotalCommits(0);
                }

                // 5️⃣ Fallback description
                if (repo.getDescription() == null) {
                    try {
                        String detailsUrl = BASE + "/repos/" + repo.getFullName();
                        Map<String, Object> details = restTemplate.exchange(
                                detailsUrl, HttpMethod.GET, new HttpEntity<>(buildHeaders()), Map.class
                        ).getBody();
                        if (details != null) repo.setDescription((String) details.get("description"));
                    } catch (Exception e) {
                        log.debug("Could not fetch description for {}: {}", repo.getFullName(), e.getMessage());
                    }
                }

                log.debug("✅ Enriched repo: {} | Topics: {} | Commits30d: {} | TotalCommits: {}",
                        repo.getName(), repo.getTopics(), repo.getCommitCount30d(), repo.getTotalCommits());

            } catch (Exception e) {
                log.warn("Error enriching repo {}: {}", repo.getName(), e.getMessage());
                repo.setTotalCommits(0);
                repo.setLanguages(Map.of());
                repo.setCommitCount30d(0);
                repo.setTopics(List.of());
            }
        });

        log.debug("Completed enrichment for {} repos", repos.size());
    }
    /* ----------------- EXISTING HELPERS ----------------- */

    public boolean fileExists(GithubRepoDto repo, String path) {
        try {
            String url = BASE + "/repos/" + repo.getFullName() + "/contents/" + path;
            ResponseEntity<Map> response = restTemplate.exchange(
                    url, HttpMethod.GET, new HttpEntity<>(buildHeaders()), Map.class
            );
            return response.getStatusCode().is2xxSuccessful()
                    && response.getBody() != null
                    && !"dir".equals(response.getBody().get("type"));
        } catch (Exception e) {
            log.debug("File not found: {} in {}", path, repo.getFullName());
            return false;
        }
    }

    public boolean dirExists(GithubRepoDto repo, String path) {
        try {
            String url = BASE + "/repos/" + repo.getFullName() + "/contents/" + path;
            ResponseEntity<List> response = restTemplate.exchange(
                    url, HttpMethod.GET, new HttpEntity<>(buildHeaders()), List.class
            );
            return response.getStatusCode().is2xxSuccessful() && response.getBody() != null;
        } catch (Exception e) {
            log.debug("Directory not found: {} in {}", path, repo.getFullName());
            return false;
        }
    }

    /* ----------------- COMMON HEADER BUILDER ----------------- */
    private HttpHeaders buildHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Accept", "application/vnd.github.mercy-preview+json");
        headers.set("X-GitHub-Api-Version", "2022-11-28");

        if (githubToken != null && !githubToken.isBlank()) {
            headers.set("Authorization", "Bearer " + githubToken);
            log.debug("Using GitHub token for API calls");
        } else {
            log.warn("No GitHub token configured - using unauthenticated requests (rate limited)");
        }

        return headers;
    }
}
