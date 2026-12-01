package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "station_evses")
public class StationEvseEntity {

    @EmbeddedId
    private StationEvseId id;

    @Column(name = "manufacturer")
    private String manufacturer;

    @Column(name = "model")
    private String model;

    @Column(name = "firmware_version")
    private String firmwareVersion;

    @Column(name = "capability_source")
    private String capabilitySource;

    @Column(name = "capability_verified_at")
    private Instant capabilityVerifiedAt;

    @Column(name = "metadata_version", nullable = false)
    private int metadataVersion = 1;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected StationEvseEntity() {}

    public StationEvseEntity(StationEvseId id) {
        this.id = id;
        this.metadataVersion = 1;
        this.createdAt = Instant.now();
    }

    public StationEvseId getId() { return id; }
    public String getManufacturer() { return manufacturer; }
    public String getModel() { return model; }
    public String getFirmwareVersion() { return firmwareVersion; }
    public String getCapabilitySource() { return capabilitySource; }
    public Instant getCapabilityVerifiedAt() { return capabilityVerifiedAt; }
    public int getMetadataVersion() { return metadataVersion; }
    public Instant getCreatedAt() { return createdAt; }
}
