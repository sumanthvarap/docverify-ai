package com.sumanth.docverify.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sumanth.docverify.domain.FieldResult;
import com.sumanth.docverify.domain.RecordStatus;
import com.sumanth.docverify.domain.VerificationRecord;
import com.sumanth.docverify.domain.VerificationRecordRepository;
import com.sumanth.docverify.domain.VerificationStatus;
import com.sumanth.docverify.extraction.DocumentExtractionException;
import com.sumanth.docverify.extraction.ExtractorRegistry;
import com.sumanth.docverify.extraction.FieldExtractor;
import com.sumanth.docverify.llm.LlmClient;
import com.sumanth.docverify.llm.LlmResponseException;
import com.sumanth.docverify.llm.ValidationRequest;
import com.sumanth.docverify.rules.FieldRule;
import com.sumanth.docverify.rules.FieldRules;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * The pipeline, in one readable method: extract text, pull out fields, ask for
 * verdicts, store the run, return it.
 */
@Service
public class DocumentVerificationService {

    private static final Logger log = LoggerFactory.getLogger(DocumentVerificationService.class);
    private static final int PREVIEW_CHARS = 2_000;

    private final ExtractorRegistry extractors;
    private final FieldExtractor fieldExtractor;
    private final LlmClient llmClient;
    private final VerificationRecordRepository repository;
    private final ObjectMapper objectMapper;

    public DocumentVerificationService(ExtractorRegistry extractors,
                                       FieldExtractor fieldExtractor,
                                       LlmClient llmClient,
                                       VerificationRecordRepository repository,
                                       ObjectMapper objectMapper) {
        this.extractors = extractors;
        this.fieldExtractor = fieldExtractor;
        this.llmClient = llmClient;
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public VerificationOutcome verify(byte[] content, String filename, String contentType, Map<String, String> expected) {
        if (content == null || content.length == 0) {
            throw new IllegalArgumentException("The uploaded file is empty.");
        }
        String safeName = filename == null || filename.isBlank() ? "upload" : filename.strip();
        long startedAt = System.nanoTime();

        String text = extractors.extract(content, contentType, safeName);
        Map<String, String> extracted = fieldExtractor.extract(text);
        if (extracted.isEmpty()) {
            throw new DocumentExtractionException(
                    "No labelled fields were found in " + safeName
                            + ". Write the document as 'Label: value' lines, for example 'Email: name@example.com'.");
        }

        ValidationRequest request = new ValidationRequest(text, extracted,
                expected == null ? Map.of() : expected, FieldRules.all());
        List<FieldResult> results = llmClient.validate(request);
        if (results == null || results.isEmpty()) {
            throw new LlmResponseException("No field verdicts were produced for " + safeName + ".");
        }

        long latencyMs = Duration.ofNanos(System.nanoTime() - startedAt).toMillis();
        RecordStatus overallStatus = summarise(results);

        VerificationRecord saved = repository.save(new VerificationRecord(
                safeName, contentType, content.length, Instant.now(), overallStatus,
                llmClient.providerName(), latencyMs, writeFields(results), preview(text)));

        log.info("Verified {} with provider={} overall={} latencyMs={}",
                safeName, llmClient.providerName(), overallStatus, latencyMs);
        return toOutcome(saved, results);
    }

    @Transactional(readOnly = true)
    public List<VerificationOutcome> history() {
        return repository.findTop50ByOrderByCreatedAtDesc().stream()
                .map(record -> toOutcome(record, readFields(record.getFieldsJson())))
                .toList();
    }

    @Transactional(readOnly = true)
    public VerificationOutcome find(UUID id) {
        VerificationRecord record = repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("No verification found with id " + id + "."));
        return toOutcome(record, readFields(record.getFieldsJson()));
    }

    /**
     * A document needs a human when a field is present but wrong, or when a
     * required field is absent. An optional field that is simply not on the
     * document is reported as MISSING but does not block the document.
     */
    private RecordStatus summarise(List<FieldResult> results) {
        Map<String, Boolean> required = FieldRules.all().stream()
                .collect(Collectors.toMap(FieldRule::field, FieldRule::required));
        for (FieldResult result : results) {
            if (result.status() == VerificationStatus.MISMATCH) {
                return RecordStatus.NEEDS_REVIEW;
            }
            if (result.status() == VerificationStatus.MISSING && required.getOrDefault(result.field(), true)) {
                return RecordStatus.NEEDS_REVIEW;
            }
        }
        return RecordStatus.VERIFIED;
    }

    private VerificationOutcome toOutcome(VerificationRecord record, List<FieldResult> fields) {
        return new VerificationOutcome(record.getId(), record.getFilename(), record.getContentType(),
                record.getSizeBytes(), record.getCreatedAt(), record.getOverallStatus(),
                record.getProvider(), record.getLatencyMs(), fields, record.getTextPreview());
    }

    private String writeFields(List<FieldResult> fields) {
        try {
            return objectMapper.writeValueAsString(fields);
        } catch (Exception e) {
            throw new IllegalStateException("Could not store the field results.", e);
        }
    }

    private List<FieldResult> readFields(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<List<FieldResult>>() { });
        } catch (Exception e) {
            throw new IllegalStateException("Could not read the stored field results.", e);
        }
    }

    private String preview(String text) {
        String trimmed = text.strip();
        return trimmed.length() <= PREVIEW_CHARS ? trimmed : trimmed.substring(0, PREVIEW_CHARS);
    }
}
