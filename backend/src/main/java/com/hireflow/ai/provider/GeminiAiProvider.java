package com.hireflow.ai.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.hireflow.ai.config.AiProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Gemini REST provider with environment-configured API key, strict timeouts, rate-limit handling,
 * and clean fallback signaling when unconfigured or unavailable.
 */
@Slf4j
@Component
public class GeminiAiProvider implements AiTextGeneratorProvider {

    private final AiProperties aiProperties;
    private final RestClient restClient;

    public GeminiAiProvider(AiProperties aiProperties) {
        this.aiProperties = aiProperties;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        int timeout = Math.max(2000, aiProperties.getGemini().getTimeoutMs());
        requestFactory.setConnectTimeout(timeout);
        requestFactory.setReadTimeout(timeout);
        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public boolean isConfigured() {
        String key = aiProperties.getGemini().getApiKey();
        return aiProperties.isEnabled() && key != null && !key.isBlank();
    }

    @Override
    public String getProviderName() {
        return isConfigured() ? "GEMINI" : "RULE_BASED_FALLBACK";
    }

    @Override
    public String getModelName() {
        return isConfigured() ? aiProperties.getGemini().getModel() : "deterministic-v1";
    }

    @Override
    public AiGenerationResult generateText(String systemPrompt, String userPrompt) {
        if (!isConfigured()) {
            return AiGenerationResult.builder()
                    .aiGenerated(false)
                    .provider("RULE_BASED_FALLBACK")
                    .model("deterministic-v1")
                    .fallbackReason("GEMINI_API_KEY is not configured; using deterministic fallback")
                    .build();
        }

        String url = aiProperties.getGemini().getBaseUrl()
                + "/models/" + aiProperties.getGemini().getModel()
                + ":generateContent";

        Map<String, Object> payload = Map.of(
                "systemInstruction", Map.of(
                        "parts", List.of(Map.of("text", systemPrompt))),
                "contents", List.of(Map.of(
                        "role", "user",
                        "parts", List.of(Map.of("text", userPrompt)))),
                "generationConfig", Map.of(
                        "temperature", 0.3,
                        "maxOutputTokens", 1200)
        );

        try {
            JsonNode response = restClient.post()
                    .uri(url)
                    .header("x-goog-api-key", aiProperties.getGemini().getApiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(JsonNode.class);

            String text = extractCandidateText(response);
            if (text == null || text.isBlank()) {
                return fallback("External AI returned an empty response");
            }
            return AiGenerationResult.builder()
                    .aiGenerated(true)
                    .provider("GEMINI")
                    .model(aiProperties.getGemini().getModel())
                    .content(text)
                    .build();
        } catch (HttpClientErrorException.TooManyRequests ex) {
            log.warn("Gemini API rate limit reached (HTTP 429); falling back to rule-based engine");
            return fallback("AI provider rate limit exceeded; using rule-based fallback");
        } catch (Exception ex) {
            log.warn("Gemini API invocation failed ({}); falling back to rule-based engine", ex.getClass().getSimpleName());
            return fallback("AI provider unavailable; using rule-based fallback");
        }
    }

    private String extractCandidateText(JsonNode root) {
        if (root == null) {
            return null;
        }
        JsonNode candidates = root.path("candidates");
        if (!candidates.isArray() || candidates.isEmpty()) {
            return null;
        }
        JsonNode parts = candidates.get(0).path("content").path("parts");
        if (!parts.isArray() || parts.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (JsonNode part : parts) {
            String text = part.path("text").asText("");
            if (!text.isEmpty()) {
                if (!sb.isEmpty()) {
                    sb.append("\n");
                }
                sb.append(text);
            }
        }
        return sb.toString().trim();
    }

    private AiGenerationResult fallback(String reason) {
        return AiGenerationResult.builder()
                .aiGenerated(false)
                .provider("RULE_BASED_FALLBACK")
                .model("deterministic-v1")
                .fallbackReason(reason)
                .build();
    }
}
