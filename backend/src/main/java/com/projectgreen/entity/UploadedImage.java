package com.projectgreen.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "uploaded_images")
public class UploadedImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "land_request_id", nullable = false)
    private LandRequest landRequest;

    @Column(name = "original_filename")
    private String originalFilename;

    @Column(name = "stored_filename", nullable = false)
    private String storedFilename;

    @Column(name = "content_type", nullable = false)
    private String contentType;

    @Column(name = "file_size_bytes", nullable = false)
    private long fileSizeBytes;

    @Column(name = "sha256_hash")
    private String sha256Hash;

    @Column(name = "storage_path", nullable = false)
    private String storagePath;

    @Column(name = "width_pixels")
    private Integer widthPixels;

    @Column(name = "height_pixels")
    private Integer heightPixels;

    @Column(name = "exif_latitude")
    private Double exifLatitude;

    @Column(name = "exif_longitude")
    private Double exifLongitude;

    @Column(name = "exif_gps_present", nullable = false)
    private boolean exifGpsPresent = false;

    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private Instant uploadedAt;

    public UploadedImage() {}

    @PrePersist
    protected void onCreate() {
        uploadedAt = Instant.now();
    }

    // ---- Getters & Setters ----

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LandRequest getLandRequest() { return landRequest; }
    public void setLandRequest(LandRequest landRequest) { this.landRequest = landRequest; }

    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }

    public String getStoredFilename() { return storedFilename; }
    public void setStoredFilename(String storedFilename) { this.storedFilename = storedFilename; }

    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }

    public long getFileSizeBytes() { return fileSizeBytes; }
    public void setFileSizeBytes(long fileSizeBytes) { this.fileSizeBytes = fileSizeBytes; }

    public String getSha256Hash() { return sha256Hash; }
    public void setSha256Hash(String sha256Hash) { this.sha256Hash = sha256Hash; }

    public String getStoragePath() { return storagePath; }
    public void setStoragePath(String storagePath) { this.storagePath = storagePath; }

    public Integer getWidthPixels() { return widthPixels; }
    public void setWidthPixels(Integer widthPixels) { this.widthPixels = widthPixels; }

    public Integer getHeightPixels() { return heightPixels; }
    public void setHeightPixels(Integer heightPixels) { this.heightPixels = heightPixels; }

    public Double getExifLatitude() { return exifLatitude; }
    public void setExifLatitude(Double exifLatitude) { this.exifLatitude = exifLatitude; }

    public Double getExifLongitude() { return exifLongitude; }
    public void setExifLongitude(Double exifLongitude) { this.exifLongitude = exifLongitude; }

    public boolean isExifGpsPresent() { return exifGpsPresent; }
    public void setExifGpsPresent(boolean exifGpsPresent) { this.exifGpsPresent = exifGpsPresent; }

    public Instant getUploadedAt() { return uploadedAt; }
}
