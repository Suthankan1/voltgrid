package com.voltgrid.station.domain.site;

import java.math.BigDecimal;

/**
 * Optional WGS84 coordinates. Both null means unknown; one-sided pairs are invalid.
 */
public record SiteGeospatialCoordinates(BigDecimal latitude, BigDecimal longitude) {
    public boolean isUnknown() {
        return latitude == null && longitude == null;
    }
}
