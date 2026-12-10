package com.sumanth.docverify.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sumanth.docverify.config.LlmProperties;
import com.sumanth.docverify.domain.FieldResult;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/** OpenAI chat completions with JSON mode turned on. */
public class OpenAiLlmClient extends AbstractHttpLlmClient {

    private static final String DEFAULT_BASE_URL = "https://api.openai.com";
    private static final String DEFAULT_MODEL = "gpt-4o-mini";

    private final String apiKey;
    private final String model;
    private final String baseUrl;

    public OpenAiLlmClient(LlmProperties properties, ObjectMapper objectMapper,
                           PromptBuilder promptBuilder, VerdictParser verdictParser) {
        super(objectMapper, promptBuilder, verdictParser,
                Duration.ofSeconds(Math.max(5, properties.getTimeoutSeconds())));
        this.apiKey = properties.getApiKey();
        this.model = defaultIfBlank(properties.getModel(), DEFAULT_MODEL);
        this.baseUrl = stripTrailingSlash(defaultIfBlank(properties.getBaseUrl(), DEFAULT_BASE_URL));
    }

    @Override
    public String providerName() {
        return "openai";
    }

    @Override
    public List<FieldResult> validate(ValidationRequest request) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("model", model);
        body.put("temperature", 0.0);
        body.putObject("response_format").put("type", "json_object");
        ArrayNode messages = body.putArray("messages");
        messages.addObject().put("role", "system").put("content", promptBuilder.systemPrompt());
        messages.addObject().put("role", "user").put("content", promptBuilder.userPrompt(request));

        String url = baseUrl + "/v1/chat/completions";
        String responseBody = postJson(url, Map.of("Authorization", "Bearer " + apiKey), body);

        JsonNode root = readTree(responseBody);
        JsonNode content = root.path("choices").path(0).path("message").path("content");
        if (content.isMissingNode() || content.asText().isBlank()) {
            throw new LlmResponseException("OpenAI returned no message content.");
        }
        return verdictParser.parse(content.asText(), request);
    }

    private JsonNode readTree(String body) {
        try {
            return objectMapper.readTree(body);
        } catch (Exception e) {
            throw new LlmResponseException("Could not parse the OpenAI response.", e);
        }
    }
}
