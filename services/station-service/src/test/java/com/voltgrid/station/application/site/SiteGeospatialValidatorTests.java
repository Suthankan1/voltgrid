package com.voltgrid.station.application.site;

import com.voltgrid.station.domain.site.SiteGeospatialCoordinates;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SiteGeospatialValidatorTests {

    private final SiteGeospatialValidator validator = new SiteGeospatialValidator();

    @Test
    void allowsFullyUnknownCoordinates() {
        assertThatCode(() -> validator.validate(new SiteGeospatialCoordinates(null, null)))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsPartialCoordinates() {
        assertThatThrownBy(() -> validator.validate(new SiteGeospatialCoordinates(BigDecimal.ONE, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("both");
    }

    @Test
    void rejectsOutOfRangeLatitude() {
        assertThatThrownBy(() -> validator.validate(new SiteGeospatialCoordinates(
                new BigDecimal("91"),
                BigDecimal.ZERO
        ))).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("latitude");
    }

    @Test
    void acceptsValidPairWithoutInventingValues() {
        assertThatCode(() -> validator.validate(new SiteGeospatialCoordinates(
                new BigDecimal("6.927100"),
                new BigDecimal("79.861200")
        ))).doesNotThrowAnyException();
    }
}
