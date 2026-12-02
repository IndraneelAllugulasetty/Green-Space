package com.projectgreen.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "land_requests")
public class LandRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_id", nullable = false, unique = true, updatable = false)
    private UUID requestId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private ProcessingStatus status = ProcessingStatus.RECEIVED;

    private Double latitude;
    private Double longitude;

    @Column(name = "altitude_meters")
    private Double altitudeMeters;

    @Column(name = "accuracy_meters")
    private Double accuracyMeters;

    @Column(name = "coordinate_source")
    private String coordinateSource;

    @Column(name = "capture_timestamp")
    private Instant captureTimestamp;

    @Column(name = "location_validated", nullable = false)
    private boolean locationValidated = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // ---- Relationships ----

    @OneToMany(mappedBy = "landRequest", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<UploadedImage> images = new ArrayList<>();

    @OneToOne(mappedBy = "landRequest", cascade = CascadeType.ALL, orphanRemoval = true)
    private ParcelInformation parcelInformation;

    @OneToMany(mappedBy = "landRequest", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LandRecord> landRecords = new ArrayList<>();

    @OneToMany(mappedBy = "landRequest", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt ASC")
    private List<ProcessingLog> processingLogs = new ArrayList<>();

    public enum ProcessingStatus {
        RECEIVED,
        VALIDATED,
        LOCATION_RESOLVED,
        PARCEL_IDENTIFIED,
        APPROXIMATE_LOCATION_ONLY,
        LAND_RECORDS_RETRIEVED,
        PARTIAL_SUCCESS,
        COMPLETED,
        FAILED
    }

    public LandRequest() {}

    @PrePersist
    protected void onCreate() {
        if (requestId == null) requestId = UUID.randomUUID();
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    // ---- Getters & Setters ----

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public UUID getRequestId() { return requestId; }
    public void setRequestId(UUID requestId) { this.requestId = requestId; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public ProcessingStatus getStatus() { return status; }
    public void setStatus(ProcessingStatus status) { this.status = status; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public Double getAltitudeMeters() { return altitudeMeters; }
    public void setAltitudeMeters(Double altitudeMeters) { this.altitudeMeters = altitudeMeters; }

    public Double getAccuracyMeters() { return accuracyMeters; }
    public void setAccuracyMeters(Double accuracyMeters) { this.accuracyMeters = accuracyMeters; }

    public String getCoordinateSource() { return coordinateSource; }
    public void setCoordinateSource(String coordinateSource) { this.coordinateSource = coordinateSource; }

    public Instant getCaptureTimestamp() { return captureTimestamp; }
    public void setCaptureTimestamp(Instant captureTimestamp) { this.captureTimestamp = captureTimestamp; }

    public boolean isLocationValidated() { return locationValidated; }
    public void setLocationValidated(boolean locationValidated) { this.locationValidated = locationValidated; }

    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public List<UploadedImage> getImages() { return images; }
    public void setImages(List<UploadedImage> images) { this.images = images; }

    public ParcelInformation getParcelInformation() { return parcelInformation; }
    public void setParcelInformation(ParcelInformation parcelInformation) { this.parcelInformation = parcelInformation; }

    public List<LandRecord> getLandRecords() { return landRecords; }
    public void setLandRecords(List<LandRecord> landRecords) { this.landRecords = landRecords; }

    public List<ProcessingLog> getProcessingLogs() { return processingLogs; }
    public void setProcessingLogs(List<ProcessingLog> processingLogs) { this.processingLogs = processingLogs; }
}
