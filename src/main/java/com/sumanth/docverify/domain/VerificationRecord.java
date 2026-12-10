package com.sumanth.docverify.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** One verification run, stored so there is a history to look at. */
@Entity
@Table(name = "verification_record")
public class VerificationRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 255)
    private String filename;

    @Column(length = 100)
    private String contentType;

    @Column(nullable = false)
    private long sizeBytes;

    @Column(nullable = false)
    private Instant createdAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RecordStatus overallStatus;

    @Column(nullable = false, length = 20)
    private String provider;

    @Column(nullable = false)
    private long latencyMs;

    /** The per-field verdicts as JSON. Kept as text so the schema stays simple. */
    @Column(name = "fields_json", nullable = false, length = 100_000)
    private String fieldsJson;

    /** First part of the extracted text, so a reviewer can see what was read. */
    @Column(name = "text_preview", length = 4_000)
    private String textPreview;

    protected VerificationRecord() {
        // for JPA
    }

    public VerificationRecord(String filename, String contentType, long sizeBytes, Instant createdAt,
                              RecordStatus overallStatus, String provider, long latencyMs,
                              String fieldsJson, String textPreview) {
        this.filename = filename;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.createdAt = createdAt;
        this.overallStatus = overallStatus;
        this.provider = provider;
        this.latencyMs = latencyMs;
        this.fieldsJson = fieldsJson;
        this.textPreview = textPreview;
    }

    public UUID getId() {
        return id;
    }

    public String getFilename() {
        return filename;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public RecordStatus getOverallStatus() {
        return overallStatus;
    }

    public String getProvider() {
        return provider;
    }

    public long getLatencyMs() {
        return latencyMs;
    }

    public String getFieldsJson() {
        return fieldsJson;
    }

    public String getTextPreview() {
        return textPreview;
    }
}
