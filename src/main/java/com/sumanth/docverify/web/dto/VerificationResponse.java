package com.sumanth.docverify.web.dto;

import com.sumanth.docverify.service.VerificationOutcome;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record VerificationResponse(
        UUID id,
        String filename,
        String contentType,
        long sizeBytes,
        Instant createdAt,
        String overallStatus,
        String provider,
        long latencyMs,
        List<FieldResultView> fields) {

    public static VerificationResponse from(VerificationOutcome outcome) {
        return new VerificationResponse(outcome.id(), outcome.filename(), outcome.contentType(),
                outcome.sizeBytes(), outcome.createdAt(), outcome.overallStatus().name(),
                outcome.provider(), outcome.latencyMs(),
                outcome.fields().stream().map(FieldResultView::from).toList());
    }
}
