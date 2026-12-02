package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.domain.ConnectorStatus;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "station_connectors")
public class StationConnectorEntity {

    @EmbeddedId
    private StationConnectorId id;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ConnectorStatus status;

    @Column(name = "status_updated_at", nullable = false)
    private Instant statusUpdatedAt;

    @Column(name = "connector_standard")
    private String connectorStandard;

    @Column(name = "power_type")
    private String powerType;

    @Column(name = "rated_current_amps")
    private BigDecimal ratedCurrentAmps;

    @Column(name = "rated_power_kw")
    private BigDecimal ratedPowerKw;

    @Column(name = "supported_commands_json")
    private String supportedCommandsJson;

    @Column(name = "capability_source")
    private String capabilitySource;

    @Column(name = "capability_verified_at")
    private Instant capabilityVerifiedAt;

    @Column(name = "capability_version", nullable = false)
    private int capabilityVersion = 1;

    @Version
    @Column(name = "row_version", nullable = false)
    private long rowVersion;

    protected StationConnectorEntity() {
    }

    public StationConnectorEntity(
            StationConnectorId id,
            ConnectorStatus status,
            Instant statusUpdatedAt
    ) {
        this.id = id;
        this.status = status;
        this.statusUpdatedAt = statusUpdatedAt;
        this.capabilityVersion = 1;
    }

    public void applyStatus(ConnectorStatus status, Instant statusUpdatedAt) {
        this.status = status;
        this.statusUpdatedAt = statusUpdatedAt;
    }

    public void applyCapability(
            String connectorStandard,
            String powerType,
            BigDecimal ratedCurrentAmps,
            BigDecimal ratedPowerKw,
            String supportedCommandsJson,
            String capabilitySource,
            Instant capabilityVerifiedAt,
            int capabilityVersion
    ) {
        this.connectorStandard = connectorStandard;
        this.powerType = powerType;
        this.ratedCurrentAmps = ratedCurrentAmps;
        this.ratedPowerKw = ratedPowerKw;
        this.supportedCommandsJson = supportedCommandsJson;
        this.capabilitySource = capabilitySource;
        this.capabilityVerifiedAt = capabilityVerifiedAt;
        this.capabilityVersion = capabilityVersion < 1 ? 1 : capabilityVersion;
    }

    public StationConnectorId getId() {
        return id;
    }

    public ConnectorStatus getStatus() {
        return status;
    }

    public Instant getStatusUpdatedAt() {
        return statusUpdatedAt;
    }

    public String getConnectorStandard() {
        return connectorStandard;
    }

    public String getPowerType() {
        return powerType;
    }

    public BigDecimal getRatedCurrentAmps() {
        return ratedCurrentAmps;
    }

    public BigDecimal getRatedPowerKw() {
        return ratedPowerKw;
    }

    public String getSupportedCommandsJson() {
        return supportedCommandsJson;
    }

    public String getCapabilitySource() {
        return capabilitySource;
    }

    public Instant getCapabilityVerifiedAt() {
        return capabilityVerifiedAt;
    }

    public int getCapabilityVersion() {
        return capabilityVersion;
    }

    public long getRowVersion() {
        return rowVersion;
    }
}
