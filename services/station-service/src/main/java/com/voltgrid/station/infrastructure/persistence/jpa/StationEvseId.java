package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class StationEvseId implements Serializable {

    @Column(name = "station_id", nullable = false)
    private String stationId;

    @Column(name = "evse_id", nullable = false)
    private int evseId;

    protected StationEvseId() {}

    public StationEvseId(String stationId, int evseId) {
        this.stationId = stationId;
        this.evseId = evseId;
    }

    public String getStationId() { return stationId; }
    public int getEvseId() { return evseId; }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof StationEvseId that)) {
            return false;
        }
        return evseId == that.evseId && Objects.equals(stationId, that.stationId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(stationId, evseId);
    }
}
