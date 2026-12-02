package com.projectgreen.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "land_records")
public class LandRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "land_request_id", nullable = false)
    private LandRequest landRequest;

    @Column(name = "source_name", nullable = false)
    private String sourceName;

    @Column(name = "source_status", nullable = false)
    @Enumerated(EnumType.STRING)
    private SourceStatus sourceStatus = SourceStatus.UNAVAILABLE;

    @Column(name = "record_data", columnDefinition = "TEXT")
    private String recordData;

    @Column(name = "owner_summary")
    private String ownerSummary;

    @Column(name = "khata_number")
    private String khataNumber;

    @Column(name = "land_classification")
    private String landClassification;

    @Column(name = "extent_display")
    private String extentDisplay;

    @Column(name = "sensitive_fields_redacted", nullable = false)
    private boolean sensitiveFieldsRedacted = true;

    @Column(name = "retrieved_at", nullable = false)
    private Instant retrievedAt;

    public enum SourceStatus {
        AVAILABLE,
        NOT_APPLICABLE,
        UNAVAILABLE,
        FAILED
    }

    public LandRecord() {}

    @PrePersist
    protected void onCreate() {
        if (retrievedAt == null) retrievedAt = Instant.now();
    }

    // ---- Getters & Setters ----

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LandRequest getLandRequest() { return landRequest; }
    public void setLandRequest(LandRequest landRequest) { this.landRequest = landRequest; }

    public String getSourceName() { return sourceName; }
    public void setSourceName(String sourceName) { this.sourceName = sourceName; }

    public SourceStatus getSourceStatus() { return sourceStatus; }
    public void setSourceStatus(SourceStatus sourceStatus) { this.sourceStatus = sourceStatus; }

    public String getRecordData() { return recordData; }
    public void setRecordData(String recordData) { this.recordData = recordData; }

    public String getOwnerSummary() { return ownerSummary; }
    public void setOwnerSummary(String ownerSummary) { this.ownerSummary = ownerSummary; }

    public String getKhataNumber() { return khataNumber; }
    public void setKhataNumber(String khataNumber) { this.khataNumber = khataNumber; }

    public String getLandClassification() { return landClassification; }
    public void setLandClassification(String landClassification) { this.landClassification = landClassification; }

    public String getExtentDisplay() { return extentDisplay; }
    public void setExtentDisplay(String extentDisplay) { this.extentDisplay = extentDisplay; }

    public boolean isSensitiveFieldsRedacted() { return sensitiveFieldsRedacted; }
    public void setSensitiveFieldsRedacted(boolean sensitiveFieldsRedacted) { this.sensitiveFieldsRedacted = sensitiveFieldsRedacted; }

    public Instant getRetrievedAt() { return retrievedAt; }
    public void setRetrievedAt(Instant retrievedAt) { this.retrievedAt = retrievedAt; }
}
