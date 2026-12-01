package com.voltgrid.station.application.evse;

import com.voltgrid.station.domain.evse.ConnectorCapability;
import com.voltgrid.station.domain.evse.ConnectorPowerType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConnectorCapabilityValidatorTests {

    private final ConnectorCapabilityValidator validator = new ConnectorCapabilityValidator();

    @Test
    void allowsFullyUnknownCapability() {
        assertThatCode(() -> validator.validate(new ConnectorCapability(null, null, null, null, null)))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsNonPositiveCurrent() {
        assertThatThrownBy(() -> validator.validate(new ConnectorCapability(
                "CCS2",
                ConnectorPowerType.DC,
                BigDecimal.ZERO,
                new BigDecimal("50"),
                null
        ))).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ratedCurrentAmps");
    }

    @Test
    void rejectsBlankStandard() {
        assertThatThrownBy(() -> validator.validate(new ConnectorCapability(
                "  ",
                ConnectorPowerType.AC,
                new BigDecimal("32"),
                new BigDecimal("7.4"),
                null
        ))).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("connectorStandard");
    }

    @Test
    void acceptsKnownValidCapabilityWithoutInventingValues() {
        assertThatCode(() -> validator.validate(new ConnectorCapability(
                "Type2",
                ConnectorPowerType.AC,
                new BigDecimal("32"),
                new BigDecimal("22"),
                "[\"RequestStartTransaction\"]"
        ))).doesNotThrowAnyException();
    }
}
