package com.voltgrid.station.application.tariff;

import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.tariff.BillCalculation;
import com.voltgrid.station.domain.tariff.QuoteSnapshot;
import com.voltgrid.station.domain.tariff.SessionUsage;
import com.voltgrid.station.domain.tariff.TariffVersion;
import com.voltgrid.station.infrastructure.persistence.jpa.TariffQuoteSnapshotEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.TariffQuoteSnapshotJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.TariffVersionJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Creates immutable pre-session quotes. Later tariff edits do not change accepted snapshots.
 * Payment capture / partner settlement is intentionally out of scope.
 */
@Service
public class TariffQuoteService {

    private final TariffVersionJpaRepository tariffRepository;
    private final TariffQuoteSnapshotJpaRepository quoteRepository;
    private final TariffVersionMapper tariffMapper;
    private final TariffVersionSelector selector;
    private final TariffBillCalculator calculator;
    private final TariffJsonCodec codec;
    private final TenantAuthorizationService authorization;
    private final Clock clock;

    public TariffQuoteService(
            TariffVersionJpaRepository tariffRepository,
            TariffQuoteSnapshotJpaRepository quoteRepository,
            TariffVersionMapper tariffMapper,
            TariffVersionSelector selector,
            TariffBillCalculator calculator,
            TariffJsonCodec codec,
            TenantAuthorizationService authorization,
            Clock clock
    ) {
        this.tariffRepository = tariffRepository;
        this.quoteRepository = quoteRepository;
        this.tariffMapper = tariffMapper;
        this.selector = selector;
        this.calculator = calculator;
        this.codec = codec;
        this.authorization = authorization;
        this.clock = clock;
    }

    @Transactional
    public QuoteSnapshot quote(
            String organizationId,
            String siteId,
            String stationId,
            Integer evseId,
            SessionUsage estimatedUsage
    ) {
        authorization.assertAuthorized(organizationId, Permission.TARIFF_READ);
        Instant quotedAt = clock.instant();
        List<TariffVersion> candidates = tariffRepository.findByOrganizationId(organizationId).stream()
                .map(tariffMapper::toDomain)
                .toList();
        TariffVersion selected = selector.select(
                candidates, organizationId, siteId, stationId, evseId, quotedAt
        ).orElseThrow(() -> new IllegalArgumentException(
                "No active tariff for organization/site/EVSE at quote time"
        ));

        BillCalculation bill = calculator.calculate(
                selected.components(), estimatedUsage, selected.roundingPolicy()
        );
        QuoteSnapshot snapshot = new QuoteSnapshot(
                "quote_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId,
                siteId,
                stationId,
                evseId,
                selected.id(),
                quotedAt,
                selected.timezone(),
                selected.currency(),
                selected.roundingPolicy(),
                selected.components(),
                estimatedUsage,
                bill
        );

        quoteRepository.save(new TariffQuoteSnapshotEntity(
                snapshot.id(),
                snapshot.organizationId(),
                snapshot.siteId(),
                snapshot.stationId(),
                snapshot.evseId(),
                snapshot.tariffVersionId(),
                snapshot.quotedAt(),
                snapshot.timezone(),
                snapshot.currency(),
                snapshot.roundingPolicy().name(),
                codec.writeComponents(snapshot.components()),
                codec.writeUsage(snapshot.usage()),
                codec.writeBill(snapshot.bill()),
                snapshot.bill().totalLkr(),
                snapshot.bill().outcome().name()
        ));
        return snapshot;
    }

    /**
     * Recompute a bill from an accepted quote's frozen components (historical reproducibility).
     */
    public BillCalculation recalculateFromSnapshot(QuoteSnapshot snapshot, SessionUsage actualUsage) {
        return calculator.calculate(snapshot.components(), actualUsage, snapshot.roundingPolicy());
    }

    @Transactional(readOnly = true)
    public QuoteSnapshot requireQuote(String organizationId, String quoteId) {
        authorization.assertAuthorized(organizationId, Permission.TARIFF_READ);
        TariffQuoteSnapshotEntity entity = quoteRepository.findById(quoteId)
                .orElseThrow(() -> new IllegalArgumentException("Quote not found: " + quoteId));
        if (!organizationId.equals(entity.getOrganizationId())) {
            throw new IllegalArgumentException("Quote not found: " + quoteId);
        }
        return new QuoteSnapshot(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getSiteId(),
                entity.getStationId(),
                entity.getEvseId(),
                entity.getTariffVersionId(),
                entity.getQuotedAt(),
                entity.getTimezone(),
                entity.getCurrency(),
                com.voltgrid.station.domain.tariff.RoundingPolicy.valueOf(entity.getRoundingPolicy()),
                codec.readComponents(entity.getComponentsJson()),
                codec.readUsage(entity.getUsageJson()),
                codec.readBill(entity.getBillJson())
        );
    }
}
