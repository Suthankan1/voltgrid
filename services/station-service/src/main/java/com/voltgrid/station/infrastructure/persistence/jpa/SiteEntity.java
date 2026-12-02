package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "sites")
public class SiteEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private String id;

    @Column(name = "organization_id", nullable = false)
    private String organizationId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "status", nullable = false)
    private String status = "ACTIVE";

    @Version
    @Column(name = "row_version", nullable = false)
    private long rowVersion;

    @Column(name = "latitude")
    private BigDecimal latitude;

    @Column(name = "longitude")
    private BigDecimal longitude;

    @Column(name = "coordinate_source")
    private String coordinateSource;

    @Column(name = "coordinates_verified_at")
    private Instant coordinatesVerifiedAt;

    @Column(name = "timezone")
    private String timezone;

    @Column(name = "entrance_instructions")
    private String entranceInstructions;

    @Column(name = "amenities_json")
    private String amenitiesJson;

    @Column(name = "accessibility_status", nullable = false)
    private String accessibilityStatus = "UNKNOWN";

    @Column(name = "metadata_version", nullable = false)
    private int metadataVersion = 1;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected SiteEntity() {}

    public SiteEntity(String id, String organizationId, String name, String status) {
        this.id = id;
        this.organizationId = organizationId;
        this.name = name;
        this.status = status != null ? status : "ACTIVE";
        this.accessibilityStatus = "UNKNOWN";
        this.metadataVersion = 1;
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public String getOrganizationId() { return organizationId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public long getRowVersion() { return rowVersion; }
    public BigDecimal getLatitude() { return latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public String getCoordinateSource() { return coordinateSource; }
    public Instant getCoordinatesVerifiedAt() { return coordinatesVerifiedAt; }
    public String getTimezone() { return timezone; }
    public String getEntranceInstructions() { return entranceInstructions; }
    public String getAmenitiesJson() { return amenitiesJson; }
    public String getAccessibilityStatus() { return accessibilityStatus; }
    public int getMetadataVersion() { return metadataVersion; }
    public Instant getCreatedAt() { return createdAt; }

    public void replaceGeospatialMetadata(
            BigDecimal latitude,
            BigDecimal longitude,
            String coordinateSource,
            Instant coordinatesVerifiedAt,
            String timezone,
            String entranceInstructions,
            String amenitiesJson,
            String accessibilityStatus,
            int metadataVersion
    ) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.coordinateSource = coordinateSource;
        this.coordinatesVerifiedAt = coordinatesVerifiedAt;
        this.timezone = timezone;
        this.entranceInstructions = entranceInstructions;
        this.amenitiesJson = amenitiesJson;
        this.accessibilityStatus = accessibilityStatus != null ? accessibilityStatus : "UNKNOWN";
        this.metadataVersion = metadataVersion;
    }
}
