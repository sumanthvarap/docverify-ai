package com.sumanth.docverify.llm;

import com.sumanth.docverify.domain.FieldResult;

import java.util.List;

/**
 * The one thing the rest of the application knows about a language model.
 *
 * <p>Mock, Gemini and OpenAI are interchangeable behind this interface, which
 * is what lets the whole service run with no API key and lets a new provider be
 * added without touching the controller, the service or the tests.</p>
 */
public interface LlmClient {

    /** Shown in the API response and stored with each record. */
    String providerName();

    List<FieldResult> validate(ValidationRequest request);
}
