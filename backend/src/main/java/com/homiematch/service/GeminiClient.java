package com.homiematch.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

/**
 * Thin client around the Google Gemini generateContent REST endpoint.
 * Deliberately dependency-light: plain RestClient + Jackson rather than a
 * full SDK, per the "minimal dependencies" project guideline.
 */
@Component
@Slf4j
public class GeminiClient {

    public record GeminiResult(int score, String explanation) {}

    private final String apiKey;
    private final String model;
    private final String endpoint;
    private final int maxRetries;
    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public GeminiClient(
            @Value("${app.ai.gemini.api-key}") String apiKey,
            @Value("${app.ai.gemini.model}") String model,
            @Value("${app.ai.gemini.endpoint}") String endpoint,
            @Value("${app.ai.gemini.timeout-ms}") int timeoutMs,
            @Value("${app.ai.gemini.max-retries}") int maxRetries) {
        this.apiKey = apiKey;
        this.model = model;
        this.endpoint = endpoint;
        this.maxRetries = maxRetries;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(timeoutMs));
        factory.setReadTimeout(Duration.ofMillis(timeoutMs));
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    /** Builds the exact prompt shape called out in the assignment's LLM usage guidance. */
    public String buildPrompt(String listingSummary, String tenantSummary) {
        return "Given this room listing: " + listingSummary +
               " and this tenant profile: " + tenantSummary +
               " compute a compatibility score from 0 to 100 based on budget and location match, " +
               "also taking the tenant's preferred move-in date and the listing's available-from date into account. " +
               "Return ONLY valid JSON in exactly this shape, with no markdown formatting: " +
               "{\"score\": number, \"explanation\": string}. " +
               "The explanation must be one or two sentences, plain text, no markdown.";
    }

    /**
     * Calls Gemini with up to (1 + maxRetries) attempts. Returns empty if the
     * API is unreachable, times out, or returns something that isn't valid,
     * in-range JSON - the caller falls back to the rule-based engine in that case.
     */
    public Optional<GeminiResult> generateCompatibility(String prompt) {
        if (!isConfigured()) {
            log.info("Gemini API key not configured - skipping AI call");
            return Optional.empty();
        }

        Exception lastError = null;
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                return Optional.of(callGemini(prompt));
            } catch (Exception ex) {
                lastError = ex;
                log.warn("Gemini call attempt {} failed: {}", attempt + 1, ex.getMessage());
            }
        }
        log.error("Gemini call failed after {} attempt(s): {}", maxRetries + 1,
                lastError != null ? lastError.getMessage() : "unknown error");
        return Optional.empty();
    }

    private GeminiResult callGemini(String prompt) {
        String url = endpoint + "/" + model + ":generateContent?key=" + apiKey;

        Map<String, Object> body = Map.of(
                "contents", new Object[]{ Map.of("parts", new Object[]{ Map.of("text", prompt) }) },
                "generationConfig", Map.of("responseMimeType", "application/json", "temperature", 0.2)
        );

        String rawResponse = restClient.post()
                .uri(url)
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);

        JsonNode root = parseQuietly(rawResponse);
        String text = root
                .path("candidates").path(0)
                .path("content").path("parts").path(0)
                .path("text").asText();

        if (text == null || text.isBlank()) {
            throw new IllegalStateException("Gemini response had no text content");
        }

        JsonNode scoreJson = parseQuietly(text.trim());
        if (!scoreJson.has("score") || !scoreJson.has("explanation")) {
            throw new IllegalStateException("Gemini JSON missing required fields");
        }

        int score = scoreJson.get("score").asInt(-1);
        if (score < 0 || score > 100) {
            throw new IllegalStateException("Gemini returned an out-of-range score: " + score);
        }

        String explanation = scoreJson.get("explanation").asText("");
        if (explanation.isBlank()) {
            throw new IllegalStateException("Gemini returned an empty explanation");
        }

        return new GeminiResult(score, explanation);
    }

    private JsonNode parseQuietly(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (Exception e) {
            throw new IllegalStateException("Invalid JSON from Gemini: " + e.getMessage(), e);
        }
    }
}
