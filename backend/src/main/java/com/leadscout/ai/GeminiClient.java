package com.leadscout.ai;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Minimal client for the Gemini API generateContent endpoint.
 * Returns Optional.empty() on any failure so callers can fall back to rules.
 */
@Component
public class GeminiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);

    private final RestClient http = RestClient.builder()
            .baseUrl("https://generativelanguage.googleapis.com")
            .build();
    private final String apiKey;
    private final String model;

    public GeminiClient(@Value("${app.gemini.api-key}") String apiKey,
                        @Value("${app.gemini.model}") String model) {
        this.apiKey = apiKey;
        this.model = model;
        if (!isEnabled()) {
            log.warn("GEMINI_API_KEY not set: using rule-based scoring and message templates.");
        }
    }

    public boolean isEnabled() {
        return apiKey != null && !apiKey.isBlank();
    }

    public String model() {
        return model;
    }

    public Optional<String> generate(String prompt, boolean jsonOutput) {
        if (!isEnabled()) return Optional.empty();

        Map<String, Object> generationConfig = jsonOutput
                ? Map.<String, Object>of("responseMimeType", "application/json", "temperature", 0.3)
                : Map.<String, Object>of("temperature", 0.7);
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", prompt)))),
                "generationConfig", generationConfig);

        try {
            JsonNode res = http.post()
                    .uri("/v1beta/models/{model}:generateContent", model)
                    .header("x-goog-api-key", apiKey)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);

            StringBuilder text = new StringBuilder();
            if (res != null) {
                for (JsonNode part : res.path("candidates").path(0).path("content").path("parts")) {
                    if (part.path("thought").asBoolean(false)) continue;
                    text.append(part.path("text").asText(""));
                }
            }
            return text.isEmpty() ? Optional.empty() : Optional.of(text.toString().trim());
        } catch (Exception e) {
            log.warn("Gemini call failed, falling back to rules: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
