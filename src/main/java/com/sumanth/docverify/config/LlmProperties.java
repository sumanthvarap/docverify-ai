package com.sumanth.docverify.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings for the language model that judges the extracted fields.
 * Everything is driven from application.yml / environment variables so the
 * same jar can run in mock mode on a laptop and against a real model in CI.
 */
@ConfigurationProperties(prefix = "docverify.llm")
public class LlmProperties {

    /** mock | gemini | openai */
    private String provider = "mock";

    /** Read from DOCVERIFY_API_KEY. Never commit a real key. */
    private String apiKey = "";

    /** Left blank to use the provider default. */
    private String model = "";

    /** Left blank to use the provider default endpoint. */
    private String baseUrl = "";

    private int timeoutSeconds = 30;

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(int timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }
}
