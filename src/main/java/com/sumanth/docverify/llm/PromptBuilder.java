package com.sumanth.docverify.llm;

import com.sumanth.docverify.rules.FieldRule;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.stream.Collectors;

/** Builds the two prompt strings. Kept separate so the wording is in one place and can be tuned. */
@Component
public class PromptBuilder {

    private static final int MAX_DOCUMENT_CHARS = 6_000;

    public String systemPrompt() {
        return """
                You verify fields extracted from a customer document.
                You are careful and literal. You never invent a value that is not in the document.
                You never change the values you are given; you only judge them.
                Reply with a single JSON object and nothing else. No prose, no markdown fence.
                """;
    }

    public String userPrompt(ValidationRequest request) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("DOCUMENT TEXT\n---\n")
                .append(truncate(request.documentText()))
                .append("\n---\n\n");

        prompt.append("EXTRACTED FIELDS\n");
        prompt.append(renderMap(request.extracted()));
        prompt.append('\n');

        prompt.append("EXPECTED RECORD\n");
        if (request.expected() == null || request.expected().isEmpty()) {
            prompt.append("none supplied\n");
        } else {
            prompt.append(renderMap(request.expected()));
        }
        prompt.append('\n');

        prompt.append("RULES\n");
        prompt.append(request.rules().stream()
                .map(rule -> "- " + rule.field()
                        + (rule.required() ? " (required)" : " (optional)")
                        + ": " + rule.ruleText())
                .collect(Collectors.joining("\n")));
        prompt.append("\n\n");

        prompt.append("""
                TASK
                Judge every field in the RULES list. For each one decide:
                - VERIFIED: the extracted value meets its rule and, when an expected record was supplied, agrees with it.
                - MISMATCH: a value is present but breaks its rule, or contradicts the expected record.
                - MISSING: the document does not contain the field.
                Where the expected record and the document disagree, quote both values in the reason.
                Keep each reason under 200 characters, in plain English, and say which rule failed.

                REPLY WITH EXACTLY THIS SHAPE
                {"fields":[{"field":"fullName","status":"VERIFIED","confidence":0.0,"reason":"..."}]}
                Use only the field names from the RULES list. Confidence is a number from 0 to 1.
                """);
        return prompt.toString();
    }

    private String renderMap(Map<String, String> values) {
        if (values == null || values.isEmpty()) {
            return "none\n";
        }
        return values.entrySet().stream()
                .map(entry -> "- " + entry.getKey() + ": " + entry.getValue())
                .collect(Collectors.joining("\n")) + "\n";
    }

    private String truncate(String text) {
        if (text == null) {
            return "";
        }
        String trimmed = text.strip();
        if (trimmed.length() <= MAX_DOCUMENT_CHARS) {
            return trimmed;
        }
        return trimmed.substring(0, MAX_DOCUMENT_CHARS) + "\n[truncated]";
    }
}
