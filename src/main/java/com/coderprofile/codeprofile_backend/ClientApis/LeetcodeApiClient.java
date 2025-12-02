package com.coderprofile.codeprofile_backend.ClientApis;

import com.coderprofile.codeprofile_backend.DTO.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Collections;

@Slf4j
@Component
public class LeetcodeApiClient {

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private static final String BASE_URL = "https://leetcode.com/graphql";

    public LeetcodeProfileDto fetchLeetcodeProfile(String username) {
        // 1️⃣ Fetch main profile
        String profileQuery = buildProfileGraphQLQuery();
        LeetcodeProfileDto dto = executeProfileQuery(username, profileQuery);

        if (dto == null) {
            throw new IllegalStateException("LeetCode profile not found or API unavailable for: " + username);
        }

        try {
            String contestQuery = buildContestGraphQLQuery();
            ContestSummaryDto contestSummary = executeContestQuery(username, contestQuery);
            dto.setContestSummary(contestSummary);
        } catch (Exception e) {
            log.warn("⚠️ Could not fetch contest data for {}: {}", username, e.getMessage());
            // Continue without contest data
        }

        return dto;
    }

    /* ----------------- GraphQL Queries ----------------- */
    private String buildProfileGraphQLQuery() {
        return """
            query getUserProfile($username: String!) {
              matchedUser(username: $username) {
                username
                profile { ranking reputation }
                submitStats: submitStatsGlobal {
                  acSubmissionNum { difficulty count submissions }
                  totalSubmissionNum { difficulty count }
                }
                problemsSolvedBeatsStats { difficulty percentage }
                userCalendar { streak totalActiveDays submissionCalendar }
              }
            }
            """;
    }

    private String buildContestGraphQLQuery() {
        return """
            query getUserContest($username: String!) {
              userContestRanking(username: $username) {
                attendedContestsCount
                rating
                globalRanking
                totalParticipants
                topPercentage
              }
            }
            """;
    }

    /* ----------------- Execute Queries ----------------- */
    private LeetcodeProfileDto executeProfileQuery(String username, String query) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Referer", "https://leetcode.com");
        headers.set("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));

        Map<String, Object> body = Map.of("query", query, "variables", Map.of("username", username));
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(BASE_URL, entity, Map.class);
            if (!response.getStatusCode().is2xxSuccessful()) {
                log.error("❌ LeetCode profile fetch failed for {}: {}", username, response.getStatusCode());
                return null;
            }

            Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
            if (data == null) {
                log.warn("⚠️ LeetCode API returned no data for {}", username);
                return null;
            }
            return mapGraphQLProfileResponse(data);
        } catch (Exception e) {
            log.error("❌ Error fetching profile for {}: {}", username, e.getMessage());
            return null;
        }
    }

    private ContestSummaryDto executeContestQuery(String username, String query) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Referer", "https://leetcode.com");
        headers.set("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));

        // Optional: If 403 still persists, add your LeetCode session cookie here:
        // headers.set("Cookie", "LEETCODE_SESSION=<your_session_cookie>");

        Map<String, Object> body = Map.of("query", query, "variables", Map.of("username", username));
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(BASE_URL, entity, Map.class);

            if (!response.getStatusCode().is2xxSuccessful()) {
                log.error("❌ Error fetching contest summary for {}: {}", username, response.getStatusCode());
                return new ContestSummaryDto();
            }

            Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
            if (data == null || data.get("userContestRanking") == null) {
                log.warn("⚠️ No contest data found for {}", username);
                return new ContestSummaryDto();
            }

            Map<String, Object> ranking = (Map<String, Object>) data.get("userContestRanking");
            ContestSummaryDto contestSummary = new ContestSummaryDto();

            contestSummary.setAttendedContestsCount(
                    ranking.get("attendedContestsCount") != null
                            ? ((Number) ranking.get("attendedContestsCount")).intValue()
                            : 0
            );
            contestSummary.setRating(
                    ranking.get("rating") != null
                            ? ((Number) ranking.get("rating")).doubleValue()
                            : 0.0
            );
            contestSummary.setGlobalRanking(
                    ranking.get("globalRanking") != null
                            ? ((Number) ranking.get("globalRanking")).intValue()
                            : 0
            );
            contestSummary.setTotalParticipants(
                    ranking.get("totalParticipants") != null
                            ? ((Number) ranking.get("totalParticipants")).intValue()
                            : 0
            );
            contestSummary.setTopPercentage(
                    ranking.get("topPercentage") != null
                            ? ((Number) ranking.get("topPercentage")).doubleValue()
                            : 0.0
            );

            return contestSummary;
        } catch (Exception e) {
            log.error("⚠️ Failed to fetch contest summary for {}: {}", username, e.getMessage());
            return new ContestSummaryDto();
        }
    }

    /* ----------------- Mapper ----------------- */
    private LeetcodeProfileDto mapGraphQLProfileResponse(Map<String, Object> data) {
        Map<String, Object> matchedUser = (Map<String, Object>) data.get("matchedUser");
        if (matchedUser == null) {
            log.warn("⚠️ matchedUser is null – username not found");
            return null;
        }

        LeetcodeProfileDto dto = new LeetcodeProfileDto();
        dto.setLeetcodeUsername((String) matchedUser.get("username"));

        // Profile
        Map<String, Object> profile = (Map<String, Object>) matchedUser.get("profile");
        if (profile != null) {
            dto.setRanking(((Number) profile.get("ranking")).intValue());
            dto.setReputation(((Number) profile.get("reputation")).intValue());
        }

        // ProblemStats - with submissions
        Map<String, Object> submitStats = (Map<String, Object>) matchedUser.get("submitStats");
        ProblemStatsDto ps = new ProblemStatsDto();

        List<Map<String, Object>> acList = (List<Map<String, Object>>) submitStats.get("acSubmissionNum");
        if (acList != null) {
            for (Map<String, Object> entry : acList) {
                String difficulty = (String) entry.get("difficulty");
                Integer count = ((Number) entry.get("count")).intValue();

                Integer submissions = entry.get("submissions") != null
                        ? ((Number) entry.get("submissions")).intValue()
                        : null;

                switch (difficulty) {
                    case "All" -> {
                        ps.setTotalSolved(count);
                        ps.setAcceptedSubmissions(submissions);
                    }
                    case "Easy" -> ps.setEasySolved(count);
                    case "Medium" -> ps.setMediumSolved(count);
                    case "Hard" -> ps.setHardSolved(count);
                }
            }
        }

        List<Map<String, Object>> totalList = (List<Map<String, Object>>) submitStats.get("totalSubmissionNum");
        if (totalList != null) {
            for (Map<String, Object> entry : totalList) {
                String difficulty = (String) entry.get("difficulty");
                Integer count = ((Number) entry.get("count")).intValue();
                if ("All".equals(difficulty)) {
                    ps.setTotalSubmissions(count);
                    break;
                }
            }
        }

        dto.setProblemStats(ps);

        // BeatStats
        List<Map<String, Object>> beats = (List<Map<String, Object>>) matchedUser.get("problemsSolvedBeatsStats");
        if (beats != null) {
            dto.setBeatStats(beats.stream().map(b -> {
                BeatStatsDto bd = new BeatStatsDto();
                bd.setDifficulty((String) b.get("difficulty"));
                bd.setPercentage(((Number) b.get("percentage")).doubleValue());
                return bd;
            }).toList());
        }

        // ActivityData
        Map<String, Object> cal = (Map<String, Object>) matchedUser.get("userCalendar");
        ActivityDataDto ad = new ActivityDataDto();
        if (cal != null) {
            ad.setStreak(((Number) cal.get("streak")).intValue());
            ad.setTotalActiveDays(((Number) cal.get("totalActiveDays")).intValue());

            Object submissionCalendarObj = cal.get("submissionCalendar");
            if (submissionCalendarObj != null) {
                try {
                    Map<String, Integer> submissionCalendar = new HashMap<>();
                    if (submissionCalendarObj instanceof String jsonString) {
                        Map<String, Object> parsed = objectMapper.readValue(jsonString, Map.class);
                        for (Map.Entry<String, Object> entry : parsed.entrySet()) {
                            submissionCalendar.put(entry.getKey(), ((Number) entry.getValue()).intValue());
                        }
                    } else if (submissionCalendarObj instanceof Map rawMap) {
                        for (Map.Entry<String, Object> entry : ((Map<String, Object>) rawMap).entrySet()) {
                            submissionCalendar.put(entry.getKey(), ((Number) entry.getValue()).intValue());
                        }
                    }
                    ad.setSubmissionCalendar(submissionCalendar);
                } catch (Exception e) {
                    log.error("Error parsing submissionCalendar: {}", e.getMessage());
                    ad.setSubmissionCalendar(new HashMap<>());
                }
            }
        }

        dto.setActivityData(ad);
        return dto;
    }
}
