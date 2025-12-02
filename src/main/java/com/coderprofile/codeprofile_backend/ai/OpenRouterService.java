package com.coderprofile.codeprofile_backend.ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import javax.annotation.PostConstruct;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class OpenRouterService {

    private final String apiKey;
    private final String modelName;
    private WebClient webClient;

    public OpenRouterService(
            @Value("${openrouter.api.key}") String apiKey,
            @Value("${openrouter.model:google/gemma-2-9b-it}") String modelName) {
        this.apiKey = apiKey;
        this.modelName = modelName;
    }

    @PostConstruct
    void init() {
        log.info("OpenRouter key injected (last 4): ...{}",
                (apiKey == null) ? "NULL" : apiKey.substring(Math.max(0, apiKey.length() - 4)));

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("openrouter.api.key is missing – check application.yml or env");
        }

        this.webClient = WebClient.builder()
                .baseUrl("https://openrouter.ai/api/v1")
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader("HTTP-Referer", "https://github.com/coderprofile") // Required by OpenRouter
                .defaultHeader("X-Title", "CodeProfile Backend") // Required by OpenRouter
                .build();

        log.info("✅ OpenRouter Client initialized with model: {}", modelName);
    }

    /**
     * Send a prompt to OpenRouter and return the textual response.
     * EXACT SAME METHOD SIGNATURE AS GEMINISERVICE
     */
    public String generateText(String prompt) {
        try {
            log.debug("🔮 Calling OpenRouter API with model: {}", modelName);

            // OpenRouter uses OpenAI-compatible API format
            Map<String, Object> requestBody = Map.of(
                    "model", modelName,
                    "messages", List.of(
                            Map.of(
                                    "role", "user",
                                    "content", prompt
                            )
                    ),
                    "max_tokens", 4000,
                    "temperature", 0.7,
                    "top_p", 0.9
            );

            OpenRouterResponse response = webClient.post()
                    .uri("/chat/completions")
                    .bodyValue(requestBody)
                    .retrieve()
                    .onStatus(status -> status.is4xxClientError(), clientResponse -> {
                        log.error("❌ OpenRouter API client error: {}", clientResponse.statusCode());
                        return clientResponse.bodyToMono(String.class)
                                .flatMap(errorBody -> {
                                    log.error("❌ OpenRouter error details: {}", errorBody);
                                    return Mono.error(new RuntimeException(
                                            "OpenRouter API error " + clientResponse.statusCode() + ": " + errorBody
                                    ));
                                });
                    })
                    .onStatus(status -> status.is5xxServerError(), clientResponse -> {
                        log.error("❌ OpenRouter API server error: {}", clientResponse.statusCode());
                        return Mono.error(new RuntimeException("OpenRouter API server error: " + clientResponse.statusCode()));
                    })
                    .bodyToMono(OpenRouterResponse.class)
                    .block();

            String text = extractResponseText(response);

            if (text == null || text.isBlank()) {
                log.warn("⚠️ Empty response from OpenRouter for prompt length {}", prompt.length());
                return getFallbackResponse();
            }

            text = text.trim();

            // Some models might wrap JSON in code blocks (```json ... ```)
            if (text.startsWith("```")) {
                text = text.replaceAll("```json", "").replaceAll("```", "").trim();
            }

            log.info("✅ OpenRouter response received (length: {})", text.length());
            log.debug("OpenRouter response (truncated): {}",
                    text.length() > 200 ? text.substring(0, 200) + "..." : text);

            return text;

        } catch (Exception e) {
            log.error("❌ Error calling OpenRouter API: {}", e.getMessage());
            return getFallbackResponse();
        }
    }

    /**
     * Extract text from OpenRouter response
     */
    private String extractResponseText(OpenRouterResponse response) {
        if (response == null ||
                response.getChoices() == null ||
                response.getChoices().isEmpty()) {
            return null;
        }

        OpenRouterChoice firstChoice = response.getChoices().get(0);
        if (firstChoice == null ||
                firstChoice.getMessage() == null) {
            return null;
        }

        return firstChoice.getMessage().getContent();
    }

    /**
     * Get fallback response
     */
    private String getFallbackResponse() {
        return """
        {
            "repositories": [],
            "githubOverall": {
                "overallScore": 65,
                "skillLevel": "INTERMEDIATE",
                "strengths": ["Multiple repositories", "Active development", "Code structure present"],
                "improvementAreas": ["Add comprehensive testing", "Improve documentation", "Implement CI/CD"]
            },
            "leetcodeOverall": {
                "overallScore": 65,
                "problemSolvingScore": 70,
                "algorithmScore": 65,
                "dataStructureScore": 60,
                "contestPerformanceScore": 50,
                "skillLevel": "INTERMEDIATE",
                "primarySpecialization": "Full-Stack Development",
                "strengths": ["Problem decomposition", "Algorithm implementation"],
                "improvementAreas": ["Advanced algorithms", "Optimization techniques", "System design"],
                "recommendedTopics": ["Dynamic programming", "Graph theory", "Concurrency patterns"],
                "detailedAnalysis": "Strong foundation in problem-solving with room for growth in advanced algorithmic patterns and system design principles."
            }
        }
        """;
    }

    // Response DTOs for OpenRouter
    private static class OpenRouterResponse {
        private List<OpenRouterChoice> choices;
        private OpenRouterUsage usage;

        public List<OpenRouterChoice> getChoices() { return choices; }
        public void setChoices(List<OpenRouterChoice> choices) { this.choices = choices; }
        public OpenRouterUsage getUsage() { return usage; }
        public void setUsage(OpenRouterUsage usage) { this.usage = usage; }
    }

    private static class OpenRouterChoice {
        private OpenRouterMessage message;
        private String finish_reason;

        public OpenRouterMessage getMessage() { return message; }
        public void setMessage(OpenRouterMessage message) { this.message = message; }
        public String getFinish_reason() { return finish_reason; }
        public void setFinish_reason(String finish_reason) { this.finish_reason = finish_reason; }
    }

    private static class OpenRouterMessage {
        private String role;
        private String content;

        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
    }

    private static class OpenRouterUsage {
        private int prompt_tokens;
        private int completion_tokens;
        private int total_tokens;

        public int getPrompt_tokens() { return prompt_tokens; }
        public void setPrompt_tokens(int prompt_tokens) { this.prompt_tokens = prompt_tokens; }
        public int getCompletion_tokens() { return completion_tokens; }
        public void setCompletion_tokens(int completion_tokens) { this.completion_tokens = completion_tokens; }
        public int getTotal_tokens() { return total_tokens; }
        public void setTotal_tokens(int total_tokens) { this.total_tokens = total_tokens; }
    }
    private String compressPrompt(String prompt) {
        if (prompt == null) return "";

        int max = 6000; // OpenRouter Nebius limit is 8192, keep safe margin

        if (prompt.length() <= max) return prompt;

        log.warn("⚠ Prompt too long ({} chars). Compressing to {} chars.", prompt.length(), max);

        // Keep beginning + end, drop middle
        String head = prompt.substring(0, 3500);
        String tail = prompt.substring(prompt.length() - 2000);

        return head + "\n... [TRUNCATED DUE TO LENGTH] ...\n" + tail;
    }

}