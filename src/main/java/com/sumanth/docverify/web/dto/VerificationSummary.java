package com.sumanth.docverify.web.dto;

import com.sumanth.docverify.domain.VerificationStatus;
import com.sumanth.docverify.service.VerificationOutcome;

import java.time.Instant;
import java.util.UUID;

public record VerificationSummary(
        UUID id,
        String filename,
        String overallStatus,
        String provider,
        long latencyMs,
        Instant createdAt,
        int fieldCount,
        int flaggedCount) {

    public static VerificationSummary from(VerificationOutcome outcome) {
        int flagged = (int) outcome.fields().stream()
                .filter(result -> result.status() != VerificationStatus.VERIFIED)
                .count();
        return new VerificationSummary(outcome.id(), outcome.filename(), outcome.overallStatus().name(),
                outcome.provider(), outcome.latencyMs(), outcome.createdAt(),
                outcome.fields().size(), flagged);
    }
}
