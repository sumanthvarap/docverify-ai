package com.sumanth.docverify.llm;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

/** Shared HTTP plumbing for the real providers. One place for timeouts and error mapping. */
abstract class AbstractHttpLlmClient implements LlmClient {

    protected final ObjectMapper objectMapper;
    protected final PromptBuilder promptBuilder;
    protected final VerdictParser verdictParser;
    private final HttpClient httpClient;
    private final Duration timeout;

    protected AbstractHttpLlmClient(ObjectMapper objectMapper, PromptBuilder promptBuilder,
                                    VerdictParser verdictParser, Duration timeout) {
        this.objectMapper = objectMapper;
        this.promptBuilder = promptBuilder;
        this.verdictParser = verdictParser;
        this.timeout = timeout;
        this.httpClient = HttpClient.newBuilder().connectTimeout(timeout).build();
    }

    protected String postJson(String url, Map<String, String> headers, Object body) {
        String json = toJson(body);
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8));
        headers.forEach(builder::header);

        try {
            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new LlmException(providerName() + " returned HTTP " + response.statusCode() + ": "
                        + truncate(response.body()));
            }
            return response.body();
        } catch (IOException e) {
            throw new LlmException("Could not reach " + providerName() + ": " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LlmException("Interrupted while calling " + providerName() + ".", e);
        }
    }

    protected String toJson(Object body) {
        try {
            return objectMapper.writeValueAsString(body);
        } catch (JsonProcessingException e) {
            throw new LlmException("Could not build the " + providerName() + " request body.", e);
        }
    }

    protected static String defaultIfBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.strip();
    }

    protected static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private static String truncate(String body) {
        if (body == null) {
            return "";
        }
        return body.length() <= 400 ? body : body.substring(0, 400) + "...";
    }
}
