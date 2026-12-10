package com.sumanth.docverify.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sumanth.docverify.llm.GeminiLlmClient;
import com.sumanth.docverify.llm.LlmClient;
import com.sumanth.docverify.llm.MockLlmClient;
import com.sumanth.docverify.llm.OpenAiLlmClient;
import com.sumanth.docverify.llm.PromptBuilder;
import com.sumanth.docverify.llm.VerdictParser;
import com.sumanth.docverify.rules.RuleEvaluator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Locale;

/**
 * Chooses the model client once, at startup.
 *
 * <p>A provider that needs a key but has none stops the application with a
 * message that says what to set. Falling back to mock mode silently would be
 * worse: the API would keep answering and nobody would notice the model was
 * never called.</p>
 */
@Configuration
public class LlmConfig {

    private static final Logger log = LoggerFactory.getLogger(LlmConfig.class);

    @Bean
    LlmClient llmClient(LlmProperties properties, ObjectMapper objectMapper,
                        PromptBuilder promptBuilder, VerdictParser verdictParser, RuleEvaluator ruleEvaluator) {
        String provider = properties.getProvider() == null
                ? "mock"
                : properties.getProvider().strip().toLowerCase(Locale.ROOT);

        switch (provider) {
            case "mock" -> {
                log.info("LLM provider: mock (no API key needed, verdicts come from the rule engine)");
                return new MockLlmClient(ruleEvaluator);
            }
            case "gemini" -> {
                requireKey(properties, "gemini", "DOCVERIFY_API_KEY");
                log.info("LLM provider: gemini");
                return new GeminiLlmClient(properties, objectMapper, promptBuilder, verdictParser);
            }
            case "openai" -> {
                requireKey(properties, "openai", "DOCVERIFY_API_KEY");
                log.info("LLM provider: openai");
                return new OpenAiLlmClient(properties, objectMapper, promptBuilder, verdictParser);
            }
            default -> throw new IllegalStateException(
                    "Unknown docverify.llm.provider '" + provider + "'. Use mock, gemini or openai.");
        }
    }

    private void requireKey(LlmProperties properties, String provider, String envVar) {
        if (properties.getApiKey() == null || properties.getApiKey().isBlank()) {
            throw new IllegalStateException(
                    "docverify.llm.provider=" + provider + " needs an API key. Set " + envVar
                            + " (or docverify.llm.api-key), or set the provider back to mock.");
        }
    }
}
