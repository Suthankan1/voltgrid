package com.voltgrid.station.application.tariff;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.security.AdministrativeAuditService;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.tariff.RoundingPolicy;
import com.voltgrid.station.domain.tariff.TariffComponent;
import com.voltgrid.station.domain.tariff.TariffScope;
import com.voltgrid.station.domain.tariff.TariffStatus;
import com.voltgrid.station.domain.tariff.TariffVersion;
import com.voltgrid.station.infrastructure.persistence.jpa.TariffVersionEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.TariffVersionJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Publishes immutable tariff versions. Existing component rows are never rewritten.
 * Does not consult CommercialActivationGate — commercial enablement stays counsel-gated elsewhere.
 */
@Service
public class TariffVersionLifecycleService {

    private final TariffVersionJpaRepository repository;
    private final TariffVersionMapper mapper;
    private final TenantAuthorizationService authorization;
    private final AdministrativeAuditService audit;
    private final Clock clock;

    public TariffVersionLifecycleService(
            TariffVersionJpaRepository repository,
            TariffVersionMapper mapper,
            TenantAuthorizationService authorization,
            AdministrativeAuditService audit,
            Clock clock
    ) {
        this.repository = repository;
        this.mapper = mapper;
        this.authorization = authorization;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TariffVersion> listOrganizationTariffs(String organizationId) {
        assertRead(organizationId);
        return repository.findByOrganizationId(organizationId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Transactional
    public TariffVersion publish(
            String organizationId,
            TariffScope scope,
            String siteId,
            String stationId,
            Integer evseId,
            String timezone,
            Instant effectiveFrom,
            List<TariffComponent> components
    ) {
        try {
            authorization.assertAuthorized(organizationId, Permission.TARIFF_MANAGE);
        } catch (TenantAccessDeniedException denied) {
            audit.recordDeniedEvent(
                    "TARIFF_VERSION_PUBLISH",
                    actorId(),
                    "USER",
                    organizationId,
                    "TARIFF",
                    organizationId,
                    "PUBLISH",
                    denied.getMessage(),
                    null
            );
            throw denied;
        }

        Instant from = effectiveFrom != null ? effectiveFrom : clock.instant();
        String zone = timezone != null && !timezone.isBlank() ? timezone : TariffVersion.DEFAULT_TIMEZONE;
        List<TariffVersionEntity> existing = repository.findByScopeKey(
                organizationId, scope.name(), siteId, stationId, evseId
        );
        int nextVersion = existing.stream().mapToInt(TariffVersionEntity::getVersion).max().orElse(0) + 1;

        for (TariffVersionEntity open : existing) {
            if ("ACTIVE".equals(open.getStatus())
                    && (open.getEffectiveTo() == null || open.getEffectiveTo().isAfter(from))) {
                if (!open.getEffectiveFrom().isBefore(from)) {
                    throw new IllegalArgumentException(
                            "New tariff effectiveFrom must be after currently active version start"
                    );
                }
                open.supersede(from);
            }
        }

        TariffVersion published = new TariffVersion(
                "tariff_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId,
                siteId,
                stationId,
                evseId,
                scope,
                nextVersion,
                TariffVersion.CURRENCY_LKR,
                zone,
                RoundingPolicy.HALF_UP_SCALE_2,
                from,
                null,
                TariffStatus.ACTIVE,
                components,
                actorId(),
                clock.instant()
        );

        TariffVersionEntity saved = repository.save(mapper.toNewEntity(published));
        audit.recordEvent(
                "TARIFF_VERSION_PUBLISH",
                actorId(),
                "USER",
                organizationId,
                "TARIFF",
                saved.getId(),
                "PUBLISH",
                "SUCCESS",
                null,
                AdministrativeAuditService.metadata(Map.of(
                        "action", "PUBLISH",
                        "siteId", siteId != null ? siteId : "",
                        "stationId", stationId != null ? stationId : "",
                        "tariffVersionId", saved.getId()
                ))
        );
        return mapper.toDomain(saved);
    }

    /**
     * Rejects in-place mutation of an existing version's pricing components.
     */
    @Transactional
    public void rejectComponentMutation(String organizationId, String tariffVersionId) {
        try {
            authorization.assertAuthorized(organizationId, Permission.TARIFF_MANAGE);
        } catch (TenantAccessDeniedException denied) {
            audit.recordDeniedEvent(
                    "TARIFF_VERSION_MUTATE",
                    actorId(),
                    "USER",
                    organizationId,
                    "TARIFF",
                    tariffVersionId,
                    "MUTATE",
                    denied.getMessage(),
                    null
            );
            throw denied;
        }

        audit.recordDeniedEvent(
                "TARIFF_VERSION_MUTATE",
                actorId(),
                "USER",
                organizationId,
                "TARIFF",
                tariffVersionId,
                "MUTATE",
                "Immutable tariff versions cannot be rewritten; publish a new version",
                null
        );
        throw new IllegalArgumentException(
                "Immutable tariff versions cannot be rewritten; publish a new version"
        );
    }

    private void assertRead(String organizationId) {
        try {
            authorization.assertAuthorized(organizationId, Permission.TARIFF_READ);
        } catch (TenantAccessDeniedException denied) {
            audit.recordDeniedEvent(
                    "TARIFF_VERSION_READ",
                    actorId(),
                    "USER",
                    organizationId,
                    "TARIFF",
                    organizationId,
                    "READ",
                    denied.getMessage(),
                    null
            );
            throw denied;
        }
    }

    private static String actorId() {
        AuthenticatedUser user = SecurityContext.get();
        return user != null ? user.userId() : "SYSTEM";
    }
}
