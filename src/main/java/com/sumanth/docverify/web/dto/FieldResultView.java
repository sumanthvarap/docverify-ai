package com.sumanth.docverify.web.dto;

import com.sumanth.docverify.domain.FieldResult;

public record FieldResultView(
        String field,
        String extractedValue,
        String expectedValue,
        String status,
        double confidence,
        String reason) {

    public static FieldResultView from(FieldResult result) {
        return new FieldResultView(result.field(), result.extractedValue(), result.expectedValue(),
                result.status().name(), result.confidence(), result.reason());
    }
}
