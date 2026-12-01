package com.voltgrid.station.application.tariff;

import com.voltgrid.station.domain.tariff.TariffScope;
import com.voltgrid.station.domain.tariff.TariffStatus;
import com.voltgrid.station.domain.tariff.TariffVersion;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Selects the effective tariff with EVSE > SITE > ORGANIZATION precedence.
 * Within a scope, highest version then latest effectiveFrom wins.
 */
@Component
public class TariffVersionSelector {

    public Optional<TariffVersion> select(
            List<TariffVersion> candidates,
            String organizationId,
            String siteId,
            String stationId,
            Integer evseId,
            Instant at
    ) {
        Objects.requireNonNull(candidates, "candidates");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(at, "at");

        List<TariffVersion> effective = candidates.stream()
                .filter(v -> organizationId.equals(v.organizationId()))
                .filter(v -> v.status() == TariffStatus.ACTIVE)
                .filter(v -> v.isEffectiveAt(at))
                .toList();

        Optional<TariffVersion> evse = best(effective.stream()
                .filter(v -> v.scope() == TariffScope.EVSE)
                .filter(v -> siteId != null && siteId.equals(v.siteId()))
                .filter(v -> stationId != null && stationId.equals(v.stationId()))
                .filter(v -> evseId != null && evseId.equals(v.evseId()))
                .toList());
        if (evse.isPresent()) {
            return evse;
        }

        Optional<TariffVersion> site = best(effective.stream()
                .filter(v -> v.scope() == TariffScope.SITE)
                .filter(v -> siteId != null && siteId.equals(v.siteId()))
                .toList());
        if (site.isPresent()) {
            return site;
        }

        return best(effective.stream()
                .filter(v -> v.scope() == TariffScope.ORGANIZATION)
                .toList());
    }

    private static Optional<TariffVersion> best(List<TariffVersion> matched) {
        return matched.stream()
                .max(Comparator
                        .comparingInt(TariffVersion::version)
                        .thenComparing(TariffVersion::effectiveFrom));
    }
}
