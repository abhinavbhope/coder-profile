package com.coderprofile.codeprofile_backend.ai;

import com.google.genai.Client;
import com.google.genai.types.GenerateContentResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;

@Service
@Slf4j
public class GeminiService {

    private final String apiKey;
    private final String modelName = "gemini-2.0-flash-exp";
    private Client client;

    public GeminiService(@Value("${gemini.api.key}") String apiKey) {
        this.apiKey = apiKey;
    }

    @PostConstruct
    void init() {
        log.info("Gemini key injected (last 4): ...{}",
                (apiKey == null) ? "NULL" : apiKey.substring(Math.max(apiKey.length() - 4, 0)));

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("gemini.api.key is missing – check application.yml or env");
        }

        this.client = Client.builder()
                .apiKey(apiKey)
                .build();

        log.info("Gemini Client initialized.");
    }

    // ------------------------------
    // 1) PROMPT COMPRESSION (IMPORTANT)
    // ------------------------------
    private String compressPrompt(String prompt) {
        if (prompt == null) return "";

        int maxLength = 12000; // Gemini Flash recommended safe size

        if (prompt.length() <= maxLength) return prompt;

        log.warn("⚠ Prompt too large ({} chars). Compressing to {} chars.",
                prompt.length(), maxLength);

        String head = prompt.substring(0, 7000);
        String tail = prompt.substring(prompt.length() - 4000);

        return head + "\n... (TRUNCATED FOR SAFETY) ...\n" + tail;
    }

    // ------------------------------
    // 2) GENERATE TEXT
    // ------------------------------
    public String generateText(String prompt) {
        try {
            String safePrompt = compressPrompt(prompt);

            GenerateContentResponse response =
                    client.models.generateContent(modelName, safePrompt, null);

            String text = response.text();

            if (text == null || text.isBlank()) {
                log.warn("⚠ Empty response from Gemini for prompt length {}", safePrompt.length());
                return "{}";
            }

            text = text.trim();

            // Clean JSON wrappers
            if (text.startsWith("```")) {
                text = text.replace("```json", "")
                        .replace("```", "")
                        .trim();
            }

            log.info("✅ Gemini returned {} chars", text.length());
            log.debug("Gemini response preview: {}",
                    text.length() > 200 ? text.substring(0, 200) + "..." : text);

            return text;

        } catch (Exception e) {
            log.error("❌ Error calling Gemini API", e);
            return "{\"error\":\"Gemini error: " + e.getMessage() + "\"}";
        }
    }
}
