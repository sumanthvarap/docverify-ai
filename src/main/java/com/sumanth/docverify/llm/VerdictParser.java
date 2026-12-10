package com.sumanth.docverify.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sumanth.docverify.domain.FieldResult;
import com.sumanth.docverify.domain.VerificationStatus;
import com.sumanth.docverify.rules.FieldRule;
import com.sumanth.docverify.rules.RuleEvaluator;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Turns the model's JSON into {@link FieldResult}s.
 *
 * <p>Three rules are enforced here, and they are the interesting part of the
 * design: the model's answer is only trusted for status, confidence and reason.
 * The values come from our own extraction. Every field in the rule set gets a
 * verdict even if the model skips it, in which case the rule engine answers
 * instead and the reason says so. An unknown field name from the model is
 * dropped.</p>
 */
@Component
public class VerdictParser {

    private final ObjectMapper objectMapper;
    private final RuleEvaluator ruleEvaluator;

    public VerdictParser(ObjectMapper objectMapper, RuleEvaluator ruleEvaluator) {
        this.objectMapper = objectMapper;
        this.ruleEvaluator = ruleEvaluator;
    }

    public List<FieldResult> parse(String raw, ValidationRequest request) {
        JsonNode root = JsonPayloads.findObject(raw, objectMapper);
        JsonNode fields = root.path("fields");
        if (!fields.isArray()) {
            throw new LlmResponseException("The model response had no 'fields' array.");
        }

        Map<String, FieldResult> byField = new HashMap<>();
        for (JsonNode node : fields) {
            String field = node.path("field").asText("").trim();
            if (field.isEmpty()) {
                continue;
            }
            byField.put(field, new FieldResult(
                    field,
                    null,
                    null,
                    readStatus(node.path("status").asText("")),
                    readConfidence(node.path("confidence")),
                    shorten(node.path("reason").asText(""))));
        }

        List<FieldResult> fallback = ruleEvaluator.evaluate(request.extracted(), request.expected());
        List<FieldResult> results = new ArrayList<>();
        for (FieldRule rule : request.rules()) {
            FieldResult fromModel = byField.get(rule.field());
            FieldResult fromRules = fallback.stream()
                    .filter(result -> result.field().equals(rule.field()))
                    .findFirst()
                    .orElse(null);

            if (fromModel == null) {
                if (fromRules != null) {
                    results.add(new FieldResult(fromRules.field(), fromRules.extractedValue(),
                            fromRules.expectedValue(), fromRules.status(), fromRules.confidence(),
                            "The model did not answer for this field, so the rule engine decided. "
                                    + fromRules.reason()));
                }
                continue;
            }

            String extractedValue = fromRules == null ? null : fromRules.extractedValue();
            String expectedValue = fromRules == null ? null : fromRules.expectedValue();
            results.add(new FieldResult(rule.field(), extractedValue, expectedValue,
                    fromModel.status(), fromModel.confidence(),
                    fromModel.reason().isBlank() ? "No reason given." : fromModel.reason()));
        }
        return results;
    }

    private VerificationStatus readStatus(String raw) {
        try {
            return VerificationStatus.valueOf(raw.strip().toUpperCase(Locale.ROOT));
        } catch (RuntimeException e) {
            throw new LlmResponseException("The model returned an unknown status: '" + raw + "'.");
        }
    }

    private double readConfidence(JsonNode node) {
        double value = node.isNumber() ? node.asDouble() : 0.5d;
        return Math.max(0d, Math.min(1d, value));
    }

    private String shorten(String reason) {
        String trimmed = reason == null ? "" : reason.strip();
        return trimmed.length() <= 300 ? trimmed : trimmed.substring(0, 297) + "...";
    }
}
