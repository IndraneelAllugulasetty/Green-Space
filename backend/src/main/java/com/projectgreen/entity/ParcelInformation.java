package com.projectgreen.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "parcel_information")
public class ParcelInformation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "land_request_id", nullable = false, unique = true)
    private LandRequest landRequest;

    @Column(nullable = false)
    private boolean matched = false;

    @Column(name = "match_confidence")
    private String matchConfidence;

    @Column(name = "survey_number")
    private String surveyNumber;

    @Column(name = "hissa_number")
    private String hissaNumber;

    @Column(name = "parcel_id")
    private String parcelId;

    private String village;
    private String hobli;
    private String taluk;
    private String district;

    @Column(columnDefinition = "VARCHAR(100) DEFAULT 'Karnataka'")
    private String state = "Karnataka";

    @Column(name = "approximate_area_sq_meters")
    private Double approximateAreaSqMeters;

    @Column(name = "boundary_data", columnDefinition = "TEXT")
    private String boundaryData;

    @Column(name = "gis_source")
    private String gisSource;

    @Column(columnDefinition = "TEXT")
    private String note;

    @Column(name = "retrieved_at", nullable = false)
    private Instant retrievedAt;

    public ParcelInformation() {}

    @PrePersist
    protected void onCreate() {
        if (retrievedAt == null) retrievedAt = Instant.now();
    }

    // ---- Getters & Setters ----

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LandRequest getLandRequest() { return landRequest; }
    public void setLandRequest(LandRequest landRequest) { this.landRequest = landRequest; }

    public boolean isMatched() { return matched; }
    public void setMatched(boolean matched) { this.matched = matched; }

    public String getMatchConfidence() { return matchConfidence; }
    public void setMatchConfidence(String matchConfidence) { this.matchConfidence = matchConfidence; }

    public String getSurveyNumber() { return surveyNumber; }
    public void setSurveyNumber(String surveyNumber) { this.surveyNumber = surveyNumber; }

    public String getHissaNumber() { return hissaNumber; }
    public void setHissaNumber(String hissaNumber) { this.hissaNumber = hissaNumber; }

    public String getParcelId() { return parcelId; }
    public void setParcelId(String parcelId) { this.parcelId = parcelId; }

    public String getVillage() { return village; }
    public void setVillage(String village) { this.village = village; }

    public String getHobli() { return hobli; }
    public void setHobli(String hobli) { this.hobli = hobli; }

    public String getTaluk() { return taluk; }
    public void setTaluk(String taluk) { this.taluk = taluk; }

    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public Double getApproximateAreaSqMeters() { return approximateAreaSqMeters; }
    public void setApproximateAreaSqMeters(Double approximateAreaSqMeters) { this.approximateAreaSqMeters = approximateAreaSqMeters; }

    public String getBoundaryData() { return boundaryData; }
    public void setBoundaryData(String boundaryData) { this.boundaryData = boundaryData; }

    public String getGisSource() { return gisSource; }
    public void setGisSource(String gisSource) { this.gisSource = gisSource; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public Instant getRetrievedAt() { return retrievedAt; }
    public void setRetrievedAt(Instant retrievedAt) { this.retrievedAt = retrievedAt; }
}
