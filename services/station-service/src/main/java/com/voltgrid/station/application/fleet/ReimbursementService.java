package com.voltgrid.station.application.fleet;

import com.voltgrid.station.domain.fleet.FleetReimbursementClaim;
import com.voltgrid.station.domain.fleet.FleetReimbursementPolicy;
import com.voltgrid.station.domain.fleet.ReimbursementChargingType;
import com.voltgrid.station.domain.fleet.ReimbursementClaimStatus;
import com.voltgrid.station.domain.fleet.ReimbursementPayoutMode;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * FLT-03 reimbursement claim foundation.
 * Accounting export is separate from payout; {@link ReimbursementPayoutMode#DISABLED}.
 */
@Service
public class ReimbursementService {

    public static final ReimbursementPayoutMode PAYOUT_MODE = ReimbursementPayoutMode.DISABLED;

    private final ReimbursementStore store;
    private final Clock clock;

    public ReimbursementService(ReimbursementStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public ReimbursementPayoutMode payoutMode() {
        return PAYOUT_MODE;
    }

    public FleetReimbursementPolicy publishPolicy(
            String organizationId,
            String fleetId,
            ReimbursementChargingType chargingType,
            String currency,
            long rateMinorPerKwh,
            Instant effectiveFrom
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(fleetId, "fleetId");
        Objects.requireNonNull(chargingType, "chargingType");
        requireNonBlank(currency, "currency");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        if (rateMinorPerKwh < 0) {
            throw new IllegalArgumentException("rateMinorPerKwh must be >= 0");
        }

        int nextVersion = store.findActivePolicy(fleetId, chargingType)
                .map(p -> p.version() + 1)
                .orElse(1);
        store.findActivePolicy(fleetId, chargingType).ifPresent(active -> {
            Instant now = clock.instant();
            store.savePolicy(new FleetReimbursementPolicy(
                    active.id(), active.organizationId(), active.fleetId(), active.version(),
                    active.chargingType(), active.currency(), active.rateMinorPerKwh(),
                    "SUPERSEDED", active.effectiveFrom(), now, active.createdAt()
            ));
        });

        Instant now = clock.instant();
        FleetReimbursementPolicy policy = new FleetReimbursementPolicy(
                "rpol_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId.trim(),
                fleetId.trim(),
                nextVersion,
                chargingType,
                currency.trim().toUpperCase(),
                rateMinorPerKwh,
                "ACTIVE",
                effectiveFrom,
                null,
                now
        );
        return store.savePolicy(policy);
    }

    public FleetReimbursementClaim submitClaim(
            String organizationId,
            String fleetId,
            String driverSubjectId,
            String vehicleId,
            ReimbursementChargingType chargingType,
            String evidenceRef,
            String sessionRef,
            long energyWh
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(fleetId, "fleetId");
        requireNonBlank(driverSubjectId, "driverSubjectId");
        requireNonBlank(evidenceRef, "evidenceRef");
        Objects.requireNonNull(chargingType, "chargingType");
        if (energyWh <= 0) {
            throw new IllegalArgumentException("energyWh must be > 0");
        }

        String evidence = evidenceRef.trim();
        if (store.findClaimByEvidence(organizationId, evidence).isPresent()) {
            throw new DuplicateReimbursementException("Duplicate evidence_ref: " + evidence);
        }

        FleetReimbursementPolicy policy = store.findActivePolicy(fleetId, chargingType)
                .filter(p -> p.covers(clock.instant()))
                .orElseThrow(() -> new IllegalArgumentException(
                        "No active reimbursement policy for " + chargingType));

        long claimedMinor = calculateClaimedMinor(energyWh, policy.rateMinorPerKwh());
        Instant now = clock.instant();
        FleetReimbursementClaim claim = new FleetReimbursementClaim(
                "rclaim_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId.trim(),
                fleetId.trim(),
                policy.id(),
                driverSubjectId.trim(),
                vehicleId == null || vehicleId.isBlank() ? null : vehicleId.trim(),
                chargingType,
                evidence,
                sessionRef == null || sessionRef.isBlank() ? null : sessionRef.trim(),
                energyWh,
                claimedMinor,
                null,
                policy.currency(),
                ReimbursementClaimStatus.SUBMITTED,
                null,
                policy.snapshot(),
                now,
                now
        );
        return store.saveClaim(claim);
    }

    public FleetReimbursementClaim markReviewed(String claimId, String note) {
        FleetReimbursementClaim current = requireClaim(claimId);
        if (current.status() != ReimbursementClaimStatus.SUBMITTED) {
            throw new IllegalStateException("Only SUBMITTED claims can be reviewed");
        }
        return saveStatus(current, ReimbursementClaimStatus.REVIEWED, null, note);
    }

    public FleetReimbursementClaim approve(String claimId, Long approvedMinor, String note) {
        FleetReimbursementClaim current = requireClaim(claimId);
        if (current.status() != ReimbursementClaimStatus.SUBMITTED
                && current.status() != ReimbursementClaimStatus.REVIEWED
                && current.status() != ReimbursementClaimStatus.ADJUSTED) {
            throw new IllegalStateException("Claim cannot be approved from " + current.status());
        }
        long amount = approvedMinor == null ? current.claimedMinor() : approvedMinor;
        if (amount < 0) {
            throw new IllegalArgumentException("approvedMinor must be >= 0");
        }
        ReimbursementClaimStatus status = amount == current.claimedMinor()
                ? ReimbursementClaimStatus.APPROVED
                : ReimbursementClaimStatus.ADJUSTED;
        return saveStatus(current, status, amount, note);
    }

    public FleetReimbursementClaim reject(String claimId, String note) {
        FleetReimbursementClaim current = requireClaim(claimId);
        if (current.status() == ReimbursementClaimStatus.EXPORTED
                || current.status() == ReimbursementClaimStatus.REJECTED) {
            throw new IllegalStateException("Claim cannot be rejected from " + current.status());
        }
        return saveStatus(current, ReimbursementClaimStatus.REJECTED, 0L, note);
    }

    public FleetReimbursementClaim exportAccounting(String claimId) {
        FleetReimbursementClaim current = requireClaim(claimId);
        if (current.status() != ReimbursementClaimStatus.APPROVED
                && current.status() != ReimbursementClaimStatus.ADJUSTED) {
            throw new IllegalStateException("Only APPROVED/ADJUSTED claims can be exported");
        }
        return saveStatus(current, ReimbursementClaimStatus.EXPORTED, current.approvedMinor(), "exported");
    }

    /** Automatic payout path — gated DISABLED. */
    public void payout(String claimId) {
        if (PAYOUT_MODE == ReimbursementPayoutMode.DISABLED) {
            throw new IllegalStateException(
                    "Reimbursement payout is DISABLED; export accounting records only"
            );
        }
        throw new UnsupportedOperationException("payout not implemented");
    }

    static long calculateClaimedMinor(long energyWh, long rateMinorPerKwh) {
        BigDecimal kwh = BigDecimal.valueOf(energyWh)
                .divide(BigDecimal.valueOf(1000), 6, RoundingMode.HALF_UP);
        return kwh.multiply(BigDecimal.valueOf(rateMinorPerKwh))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
    }

    private FleetReimbursementClaim saveStatus(
            FleetReimbursementClaim current,
            ReimbursementClaimStatus status,
            Long approvedMinor,
            String note
    ) {
        Instant now = clock.instant();
        return store.saveClaim(new FleetReimbursementClaim(
                current.id(), current.organizationId(), current.fleetId(), current.policyId(),
                current.driverSubjectId(), current.vehicleId(), current.chargingType(),
                current.evidenceRef(), current.sessionRef(), current.energyWh(),
                current.claimedMinor(), approvedMinor, current.currency(), status, note,
                current.policySnapshot(), current.createdAt(), now
        ));
    }

    private FleetReimbursementClaim requireClaim(String claimId) {
        requireNonBlank(claimId, "claimId");
        return store.findClaimById(claimId)
                .orElseThrow(() -> new IllegalArgumentException("Claim not found"));
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
