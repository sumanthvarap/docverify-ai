package com.sumanth.docverify.domain;

/**
 * The verdict for one field.
 *
 * <p>The values ({@code extractedValue}, {@code expectedValue}) always come from
 * our own extraction step, never from the model. The model only supplies the
 * judgement: status, confidence and reason. That keeps a hallucinated value from
 * ever reaching the caller or the database.</p>
 */
public record FieldResult(
        String field,
        String extractedValue,
        String expectedValue,
        VerificationStatus status,
        double confidence,
        String reason) {
}
