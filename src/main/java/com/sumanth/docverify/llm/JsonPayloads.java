package com.sumanth.docverify.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Pulls a JSON object out of whatever the model actually sent back.
 *
 * <p>Even with a strict prompt, models wrap JSON in a markdown fence or add a
 * sentence around it now and then. Recovering the object here is cheaper and
 * more reliable than retrying the call.</p>
 */
final class JsonPayloads {

    private JsonPayloads() {
    }

    static JsonNode findObject(String raw, ObjectMapper mapper) {
        if (raw == null || raw.isBlank()) {
            throw new LlmResponseException("The model returned an empty response.");
        }
        String cleaned = raw.strip();
        if (cleaned.startsWith("```")) {
            int firstNewline = cleaned.indexOf('\n');
            cleaned = firstNewline >= 0 ? cleaned.substring(firstNewline + 1) : cleaned;
            int fence = cleaned.lastIndexOf("```");
            if (fence >= 0) {
                cleaned = cleaned.substring(0, fence);
            }
            cleaned = cleaned.strip();
        }
        JsonNode direct = tryParse(cleaned, mapper);
        if (direct != null) {
            return direct;
        }
        int start = cleaned.indexOf('{');
        int end = cleaned.lastIndexOf('}');
        if (start >= 0 && end > start) {
            JsonNode inner = tryParse(cleaned.substring(start, end + 1), mapper);
            if (inner != null) {
                return inner;
            }
        }
        throw new LlmResponseException("The model response did not contain a JSON object.");
    }

    private static JsonNode tryParse(String candidate, ObjectMapper mapper) {
        try {
            JsonNode node = mapper.readTree(candidate);
            return node != null && node.isObject() ? node : null;
        } catch (Exception e) {
            return null;
        }
    }
}
