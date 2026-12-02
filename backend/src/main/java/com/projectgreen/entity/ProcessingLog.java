package com.projectgreen.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "processing_logs")
public class ProcessingLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "land_request_id", nullable = false)
    private LandRequest landRequest;

    @Column(name = "step_name", nullable = false)
    private String stepName;

    @Column(nullable = false)
    private String status;

    @Column(columnDefinition = "TEXT")
    private String message;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public ProcessingLog() {}

    public ProcessingLog(LandRequest landRequest, String stepName, String status, String message, Long durationMs) {
        this.landRequest = landRequest;
        this.stepName = stepName;
        this.status = status;
        this.message = message;
        this.durationMs = durationMs;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }

    // ---- Getters & Setters ----

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LandRequest getLandRequest() { return landRequest; }
    public void setLandRequest(LandRequest landRequest) { this.landRequest = landRequest; }

    public String getStepName() { return stepName; }
    public void setStepName(String stepName) { this.stepName = stepName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public Long getDurationMs() { return durationMs; }
    public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }

    public Instant getCreatedAt() { return createdAt; }
}
