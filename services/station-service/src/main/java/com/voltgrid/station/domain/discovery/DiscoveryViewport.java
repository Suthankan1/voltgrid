package com.voltgrid.station.domain.discovery;

import java.math.BigDecimal;
import java.util.Objects;

public record DiscoveryViewport(
        BigDecimal southLat,
        BigDecimal westLng,
        BigDecimal northLat,
        BigDecimal eastLng
) {
    private static final BigDecimal MAX_SPAN = new BigDecimal("10");

    public DiscoveryViewport {
        Objects.requireNonNull(southLat, "southLat");
        Objects.requireNonNull(westLng, "westLng");
        Objects.requireNonNull(northLat, "northLat");
        Objects.requireNonNull(eastLng, "eastLng");
        if (southLat.compareTo(northLat) >= 0) {
            throw new IllegalArgumentException("southLat must be < northLat");
        }
        if (westLng.compareTo(eastLng) >= 0) {
            throw new IllegalArgumentException("westLng must be < eastLng");
        }
        if (southLat.compareTo(new BigDecimal("-90")) < 0 || northLat.compareTo(new BigDecimal("90")) > 0) {
            throw new IllegalArgumentException("latitude out of range");
        }
        if (westLng.compareTo(new BigDecimal("-180")) < 0 || eastLng.compareTo(new BigDecimal("180")) > 0) {
            throw new IllegalArgumentException("longitude out of range");
        }
        if (northLat.subtract(southLat).compareTo(MAX_SPAN) > 0
                || eastLng.subtract(westLng).compareTo(MAX_SPAN) > 0) {
            throw new IllegalArgumentException("viewport span must be <= 10 degrees");
        }
    }

    public boolean contains(BigDecimal latitude, BigDecimal longitude) {
        if (latitude == null || longitude == null) {
            return false;
        }
        return latitude.compareTo(southLat) >= 0
                && latitude.compareTo(northLat) <= 0
                && longitude.compareTo(westLng) >= 0
                && longitude.compareTo(eastLng) <= 0;
    }
}
