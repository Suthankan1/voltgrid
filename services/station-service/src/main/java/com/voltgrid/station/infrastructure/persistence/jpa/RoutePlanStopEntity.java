package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "route_plan_stops")
public class RoutePlanStopEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "route_request_id", nullable = false, length = 64)
    private String routeRequestId;

    @Column(name = "sequence_no", nullable = false)
    private int sequenceNo;

    @Column(name = "station_id", length = 255)
    private String stationId;

    @Column(name = "stop_lat", nullable = false, precision = 9, scale = 6)
    private BigDecimal stopLat;

    @Column(name = "stop_lon", nullable = false, precision = 9, scale = 6)
    private BigDecimal stopLon;

    @Column(name = "freshness_status", nullable = false, length = 32)
    private String freshnessStatus;

    @Column(name = "estimated_stop_minutes")
    private Integer estimatedStopMinutes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected RoutePlanStopEntity() {
    }

    public RoutePlanStopEntity(
            String id,
            String routeRequestId,
            int sequenceNo,
            String stationId,
            BigDecimal stopLat,
            BigDecimal stopLon,
            String freshnessStatus,
            Integer estimatedStopMinutes,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.routeRequestId = Objects.requireNonNull(routeRequestId, "routeRequestId");
        this.sequenceNo = sequenceNo;
        this.stationId = stationId;
        this.stopLat = Objects.requireNonNull(stopLat, "stopLat");
        this.stopLon = Objects.requireNonNull(stopLon, "stopLon");
        this.freshnessStatus = Objects.requireNonNull(freshnessStatus, "freshnessStatus");
        this.estimatedStopMinutes = estimatedStopMinutes;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public String getId() {
        return id;
    }

    public String getRouteRequestId() {
        return routeRequestId;
    }

    public int getSequenceNo() {
        return sequenceNo;
    }

    public String getStationId() {
        return stationId;
    }

    public BigDecimal getStopLat() {
        return stopLat;
    }

    public BigDecimal getStopLon() {
        return stopLon;
    }

    public String getFreshnessStatus() {
        return freshnessStatus;
    }

    public Integer getEstimatedStopMinutes() {
        return estimatedStopMinutes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
