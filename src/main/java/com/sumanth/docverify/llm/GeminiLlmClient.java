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

/** Google Gemini through the generateContent REST endpoint. */
public class GeminiLlmClient extends AbstractHttpLlmClient {

    private static final String DEFAULT_BASE_URL = "https://generativelanguage.googleapis.com";
    private static final String DEFAULT_MODEL = "gemini-2.0-flash";

    private final String apiKey;
    private final String model;
    private final String baseUrl;

    public GeminiLlmClient(LlmProperties properties, ObjectMapper objectMapper,
                           PromptBuilder promptBuilder, VerdictParser verdictParser) {
        super(objectMapper, promptBuilder, verdictParser,
                Duration.ofSeconds(Math.max(5, properties.getTimeoutSeconds())));
        this.apiKey = properties.getApiKey();
        this.model = defaultIfBlank(properties.getModel(), DEFAULT_MODEL);
        this.baseUrl = stripTrailingSlash(defaultIfBlank(properties.getBaseUrl(), DEFAULT_BASE_URL));
    }

    @Override
    public String providerName() {
        return "gemini";
    }

    @Override
    public List<FieldResult> validate(ValidationRequest request) {
        ObjectNode body = objectMapper.createObjectNode();
        ArrayNode contents = body.putArray("contents");
        ObjectNode turn = contents.addObject();
        turn.put("role", "user");
        ArrayNode parts = turn.putArray("parts");
        parts.addObject().put("text", promptBuilder.systemPrompt() + "\n\n" + promptBuilder.userPrompt(request));
        ObjectNode generation = body.putObject("generationConfig");
        generation.put("temperature", 0.0);
        generation.put("responseMimeType", "application/json");

        String url = baseUrl + "/v1beta/models/" + model + ":generateContent";
        String responseBody = postJson(url, Map.of("x-goog-api-key", apiKey), body);

        JsonNode root = readTree(responseBody);
        JsonNode text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
        if (text.isMissingNode() || text.asText().isBlank()) {
            String blockReason = root.path("promptFeedback").path("blockReason").asText("");
            throw new LlmResponseException(blockReason.isBlank()
                    ? "Gemini returned no text."
                    : "Gemini blocked the request: " + blockReason);
        }
        return verdictParser.parse(text.asText(), request);
    }

    private JsonNode readTree(String body) {
        try {
            return objectMapper.readTree(body);
        } catch (Exception e) {
            throw new LlmResponseException("Could not parse the Gemini response.", e);
        }
    }
}
