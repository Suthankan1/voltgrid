package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "route_plan_requests")
public class RoutePlanRequestEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "driver_subject_id", nullable = false, length = 255)
    private String driverSubjectId;

    @Column(name = "origin_lat", nullable = false, precision = 9, scale = 6)
    private BigDecimal originLat;

    @Column(name = "origin_lon", nullable = false, precision = 9, scale = 6)
    private BigDecimal originLon;

    @Column(name = "dest_lat", nullable = false, precision = 9, scale = 6)
    private BigDecimal destLat;

    @Column(name = "dest_lon", nullable = false, precision = 9, scale = 6)
    private BigDecimal destLon;

    @Column(name = "vehicle_id", length = 64)
    private String vehicleId;

    @Column(name = "connector_type", length = 64)
    private String connectorType;

    @Column(name = "location_consent", nullable = false)
    private boolean locationConsent;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "uncertainty_note", nullable = false)
    private String uncertaintyNote;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected RoutePlanRequestEntity() {
    }

    public RoutePlanRequestEntity(
            String id,
            String organizationId,
            String driverSubjectId,
            BigDecimal originLat,
            BigDecimal originLon,
            BigDecimal destLat,
            BigDecimal destLon,
            String vehicleId,
            String connectorType,
            boolean locationConsent,
            String status,
            String uncertaintyNote,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.driverSubjectId = Objects.requireNonNull(driverSubjectId, "driverSubjectId");
        this.originLat = Objects.requireNonNull(originLat, "originLat");
        this.originLon = Objects.requireNonNull(originLon, "originLon");
        this.destLat = Objects.requireNonNull(destLat, "destLat");
        this.destLon = Objects.requireNonNull(destLon, "destLon");
        this.vehicleId = vehicleId;
        this.connectorType = connectorType;
        this.locationConsent = locationConsent;
        this.status = Objects.requireNonNull(status, "status");
        this.uncertaintyNote = Objects.requireNonNull(uncertaintyNote, "uncertaintyNote");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public String getId() {
        return id;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getDriverSubjectId() {
        return driverSubjectId;
    }

    public BigDecimal getOriginLat() {
        return originLat;
    }

    public BigDecimal getOriginLon() {
        return originLon;
    }

    public BigDecimal getDestLat() {
        return destLat;
    }

    public BigDecimal getDestLon() {
        return destLon;
    }

    public String getVehicleId() {
        return vehicleId;
    }

    public String getConnectorType() {
        return connectorType;
    }

    public boolean isLocationConsent() {
        return locationConsent;
    }

    public String getStatus() {
        return status;
    }

    public String getUncertaintyNote() {
        return uncertaintyNote;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
