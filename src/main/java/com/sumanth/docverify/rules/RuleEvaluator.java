package com.sumanth.docverify.rules;

import com.sumanth.docverify.domain.FieldResult;
import com.sumanth.docverify.domain.VerificationStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Applies the rule set without any model involved.
 *
 * <p>Two jobs: it is the whole validator in mock mode, and it is the fallback
 * for any field the model forgets to answer for. Because it is pure and takes
 * plain maps, it is also the easiest part of the application to unit test.</p>
 */
@Component
public class RuleEvaluator {

    private static final double CONFIDENCE_VERIFIED = 0.95;
    private static final double CONFIDENCE_MISMATCH = 0.90;
    private static final double CONFIDENCE_MISSING = 0.85;

    public List<FieldResult> evaluate(Map<String, String> extracted, Map<String, String> expected) {
        List<FieldResult> results = new ArrayList<>();
        for (FieldRule rule : FieldRules.all()) {
            results.add(evaluate(rule, extracted, expected));
        }
        return results;
    }

    FieldResult evaluate(FieldRule rule, Map<String, String> extracted, Map<String, String> expected) {
        String value = valueOf(extracted, rule.field());
        String expectedValue = valueOf(expected, rule.field());

        if (value == null) {
            if (expectedValue != null) {
                return new FieldResult(rule.field(), null, expectedValue, VerificationStatus.MISMATCH,
                        CONFIDENCE_MISMATCH,
                        "The expected record has " + rule.field() + " but the document does not show it.");
            }
            return new FieldResult(rule.field(), null, null,
                    rule.required() ? VerificationStatus.MISSING : VerificationStatus.MISSING,
                    CONFIDENCE_MISSING,
                    "The document does not contain " + rule.field() + ".");
        }

        if (rule.patternRegex() != null && !value.matches(rule.patternRegex())) {
            return new FieldResult(rule.field(), value, expectedValue, VerificationStatus.MISMATCH,
                    CONFIDENCE_MISMATCH,
                    "Value does not meet the rule: " + rule.ruleText() + ".");
        }

        if (!rule.extraCheck().test(value)) {
            return new FieldResult(rule.field(), value, expectedValue, VerificationStatus.MISMATCH,
                    CONFIDENCE_MISMATCH, rule.extraCheckFailureReason() + ".");
        }

        if (expectedValue != null && !comparable(value).equals(comparable(expectedValue))) {
            return new FieldResult(rule.field(), value, expectedValue, VerificationStatus.MISMATCH,
                    CONFIDENCE_MISMATCH,
                    "The document shows " + value + " but the expected record shows " + expectedValue + ".");
        }

        String reason = expectedValue != null
                ? "Well formed and matches the expected record."
                : "Well formed and meets the rule.";
        return new FieldResult(rule.field(), value, expectedValue, VerificationStatus.VERIFIED,
                CONFIDENCE_VERIFIED, reason);
    }

    private static String valueOf(Map<String, String> values, String field) {
        if (values == null) {
            return null;
        }
        String value = values.get(field);
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    /** Loose comparison: case, spaces and punctuation do not make two values different. */
    private static String comparable(String value) {
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }
}
