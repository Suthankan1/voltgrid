package com.voltgrid.station.application.roaming;

import com.voltgrid.station.domain.roaming.RoamingCdrReconcileRecord;
import com.voltgrid.station.domain.roaming.RoamingReconcileStatus;
import com.voltgrid.station.domain.roaming.RoamingSettlementMode;
import com.voltgrid.station.domain.settlement.RoamingExportMode;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * INT-02 roaming settlement foundation.
 * {@link RoamingSettlementMode#DISABLED} and {@link RoamingExportMode#DISABLED} — sandbox CDR reconcile only.
 */
@Service
public class RoamingSettlementService {

    public static final RoamingSettlementMode SETTLEMENT_MODE = RoamingSettlementMode.DISABLED;

    private final RoamingStore store;
    private final Clock clock;

    public RoamingSettlementService(RoamingStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public RoamingSettlementMode settlementMode() {
        return SETTLEMENT_MODE;
    }

    public RoamingExportMode exportMode() {
        return RoamingExportMode.DISABLED;
    }

    public RoamingCdrReconcileRecord reconcileSandboxCdr(
            String organizationId,
            String partnerPartyId,
            String cdrId,
            String tariffVersionId,
            BigDecimal expectedAmountLkr,
            BigDecimal partnerAmountLkr
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(partnerPartyId, "partnerPartyId");
        requireNonBlank(cdrId, "cdrId");
        requireNonBlank(tariffVersionId, "tariffVersionId");
        Objects.requireNonNull(expectedAmountLkr, "expectedAmountLkr");
        Objects.requireNonNull(partnerAmountLkr, "partnerAmountLkr");

        Instant now = clock.instant();
        boolean match = expectedAmountLkr.setScale(2).compareTo(partnerAmountLkr.setScale(2)) == 0;
        return store.save(new RoamingCdrReconcileRecord(
                newId(),
                organizationId.trim(),
                partnerPartyId.trim(),
                cdrId.trim(),
                tariffVersionId.trim(),
                expectedAmountLkr.setScale(2),
                partnerAmountLkr.setScale(2),
                match ? RoamingReconcileStatus.MATCHED_SANDBOX : RoamingReconcileStatus.MISMATCH,
                false,
                match
                        ? "Sandbox CDR matched tariff snapshot; live settlement DISABLED"
                        : "Sandbox CDR mismatch vs tariff snapshot; live settlement DISABLED",
                1,
                now,
                now
        ));
    }

    public void settleLiveWithPartner(String reconcileId) {
        if (SETTLEMENT_MODE == RoamingSettlementMode.DISABLED) {
            throw new IllegalStateException(
                    "Roaming settlement is DISABLED; sandbox CDR reconcile only"
            );
        }
        throw new UnsupportedOperationException("live settlement not implemented");
    }

    public boolean mayExportOrPayPartner() {
        return false;
    }

    private static String newId() {
        return "rcr_" + UUID.randomUUID().toString().replace("-", "");
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
