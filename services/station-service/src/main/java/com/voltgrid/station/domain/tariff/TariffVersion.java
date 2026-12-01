package com.voltgrid.station.domain.tariff;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Immutable versioned tariff. Later edits publish a new version; accepted quotes keep their snapshot.
 */
public record TariffVersion(
        String id,
        String organizationId,
        String siteId,
        String stationId,
        Integer evseId,
        TariffScope scope,
        int version,
        String currency,
        String timezone,
        RoundingPolicy roundingPolicy,
        Instant effectiveFrom,
        Instant effectiveTo,
        TariffStatus status,
        List<TariffComponent> components,
        String createdBy,
        Instant createdAt
) {
    public static final String CURRENCY_LKR = "LKR";
    public static final String DEFAULT_TIMEZONE = "Asia/Colombo";

    public TariffVersion {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(timezone, "timezone");
        Objects.requireNonNull(roundingPolicy, "roundingPolicy");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(components, "components");
        Objects.requireNonNull(createdBy, "createdBy");
        Objects.requireNonNull(createdAt, "createdAt");
        if (version < 1) {
            throw new IllegalArgumentException("version must be >= 1");
        }
        if (!CURRENCY_LKR.equals(currency)) {
            throw new IllegalArgumentException("Only LKR currency is supported in this foundation");
        }
        if (components.isEmpty()) {
            throw new IllegalArgumentException("components must not be empty");
        }
        validateScope(scope, siteId, stationId, evseId);
        if (effectiveTo != null && !effectiveTo.isAfter(effectiveFrom)) {
            throw new IllegalArgumentException("effectiveTo must be after effectiveFrom when set");
        }
        components = List.copyOf(components);
    }

    public boolean isEffectiveAt(Instant instant) {
        Objects.requireNonNull(instant, "instant");
        if (status != TariffStatus.ACTIVE && status != TariffStatus.SUPERSEDED) {
            return false;
        }
        if (instant.isBefore(effectiveFrom)) {
            return false;
        }
        return effectiveTo == null || instant.isBefore(effectiveTo);
    }

    /** Historical reproducibility uses the version interval regardless of ACTIVE/SUPERSEDED. */
    public boolean coversInstant(Instant instant) {
        Objects.requireNonNull(instant, "instant");
        if (instant.isBefore(effectiveFrom)) {
            return false;
        }
        return effectiveTo == null || instant.isBefore(effectiveTo);
    }

    private static void validateScope(
            TariffScope scope,
            String siteId,
            String stationId,
            Integer evseId
    ) {
        switch (scope) {
            case ORGANIZATION -> {
                if (siteId != null || stationId != null || evseId != null) {
                    throw new IllegalArgumentException("ORGANIZATION scope must not set site/station/evse");
                }
            }
            case SITE -> {
                if (siteId == null || siteId.isBlank() || stationId != null || evseId != null) {
                    throw new IllegalArgumentException("SITE scope requires siteId only");
                }
            }
            case EVSE -> {
                if (siteId == null || siteId.isBlank()
                        || stationId == null || stationId.isBlank()
                        || evseId == null || evseId <= 0) {
                    throw new IllegalArgumentException("EVSE scope requires siteId, stationId and positive evseId");
                }
            }
        }
    }
}
