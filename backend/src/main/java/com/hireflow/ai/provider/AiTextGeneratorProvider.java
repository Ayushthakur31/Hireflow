package com.hireflow.ai.provider;

/**
 * Provider-agnostic LLM text generation contract ready for future Spring AI / Gemini adapters.
 */
public interface AiTextGeneratorProvider {

    boolean isConfigured();

    String getProviderName();

    String getModelName();

    AiGenerationResult generateText(String systemPrompt, String userPrompt);
}
