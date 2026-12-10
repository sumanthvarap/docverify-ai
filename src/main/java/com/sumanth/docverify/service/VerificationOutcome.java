package com.sumanth.docverify.service;

import com.sumanth.docverify.domain.FieldResult;
import com.sumanth.docverify.domain.RecordStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** What the service hands back: one verification run plus its per-field verdicts. */
public record VerificationOutcome(
        UUID id,
        String filename,
        String contentType,
        long sizeBytes,
        Instant createdAt,
        RecordStatus overallStatus,
        String provider,
        long latencyMs,
        List<FieldResult> fields,
        String textPreview) {
}
