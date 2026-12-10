package com.sumanth.docverify.rules;

import java.util.function.Predicate;

/**
 * One field we know how to check.
 *
 * <p>The rule is data plus a predicate, so the engine that applies it never
 * changes when a new check is added. The same rule text is also rendered into
 * the prompt, which keeps the offline rule engine and the model looking at the
 * same instructions.</p>
 */
public record FieldRule(
        String field,
        boolean required,
        String patternRegex,
        String ruleText,
        Predicate<String> extraCheck,
        String extraCheckFailureReason) {

    public static FieldRule of(String field, boolean required, String patternRegex, String ruleText) {
        return new FieldRule(field, required, patternRegex, ruleText, value -> true, "");
    }
}
