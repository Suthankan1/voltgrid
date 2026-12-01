package com.voltgrid.station.application.evse;

import com.voltgrid.station.domain.evse.ConnectorCapability;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Validates CORE-03 connector capability inputs. Does not invent ratings or enable unsupported commands.
 */
@Component
public class ConnectorCapabilityValidator {

    public void validate(ConnectorCapability capability) {
        if (capability == null || capability.isFullyUnknown()) {
            return;
        }
        if (capability.ratedCurrentAmps() != null
                && capability.ratedCurrentAmps().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("ratedCurrentAmps must be positive when known");
        }
        if (capability.ratedPowerKw() != null
                && capability.ratedPowerKw().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("ratedPowerKw must be positive when known");
        }
        if (capability.connectorStandard() != null && capability.connectorStandard().isBlank()) {
            throw new IllegalArgumentException("connectorStandard must not be blank when provided");
        }
    }
}
