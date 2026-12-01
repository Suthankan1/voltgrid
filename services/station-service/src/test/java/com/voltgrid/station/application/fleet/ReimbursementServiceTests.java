package com.voltgrid.station.application.fleet;

import com.voltgrid.station.domain.fleet.ReimbursementChargingType;
import com.voltgrid.station.domain.fleet.ReimbursementClaimStatus;
import com.voltgrid.station.domain.fleet.ReimbursementPayoutMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReimbursementServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private ReimbursementService service;

    @BeforeEach
    void setUp() {
        service = new ReimbursementService(new InMemoryReimbursementStore(), CLOCK);
        service.publishPolicy(
                "org-a", "fleet-1", ReimbursementChargingType.HOME, "LKR", 5000, NOW.minusSeconds(60)
        );
    }

    @Test
    void payoutStaysDisabledAndCalculatesClaimedAmount() {
        assertThat(service.payoutMode()).isEqualTo(ReimbursementPayoutMode.DISABLED);
        assertThat(ReimbursementService.calculateClaimedMinor(2500, 5000)).isEqualTo(12500);

        var claim = service.submitClaim(
                "org-a", "fleet-1", "driver-1", "veh-1",
                ReimbursementChargingType.HOME, "evd-1", "sess-1", 2500
        );
        assertThat(claim.status()).isEqualTo(ReimbursementClaimStatus.SUBMITTED);
        assertThat(claim.claimedMinor()).isEqualTo(12500);
        assertThat(claim.policySnapshot()).contains("rateMinorPerKwh=5000");

        assertThatThrownBy(() -> service.payout(claim.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }

    @Test
    void rejectsDuplicateEvidenceAndUnsupportedChargingType() {
        service.submitClaim(
                "org-a", "fleet-1", "driver-1", null,
                ReimbursementChargingType.HOME, "evd-dup", null, 1000
        );
        assertThatThrownBy(() -> service.submitClaim(
                "org-a", "fleet-1", "driver-2", null,
                ReimbursementChargingType.HOME, "evd-dup", null, 1000
        )).isInstanceOf(DuplicateReimbursementException.class);

        assertThatThrownBy(() -> service.submitClaim(
                "org-a", "fleet-1", "driver-1", null,
                ReimbursementChargingType.PUBLIC, "evd-public", null, 1000
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("No active reimbursement policy");
    }

    @Test
    void reviewApprovePartialAdjustExportLifecycle() {
        var claim = service.submitClaim(
                "org-a", "fleet-1", "driver-1", "veh-1",
                ReimbursementChargingType.HOME, "evd-flow", "sess-9", 2000
        );
        service.markReviewed(claim.id(), "looks ok");
        var adjusted = service.approve(claim.id(), 8000L, "partial");
        assertThat(adjusted.status()).isEqualTo(ReimbursementClaimStatus.ADJUSTED);
        assertThat(adjusted.approvedMinor()).isEqualTo(8000L);

        var exported = service.exportAccounting(claim.id());
        assertThat(exported.status()).isEqualTo(ReimbursementClaimStatus.EXPORTED);

        var full = service.submitClaim(
                "org-a", "fleet-1", "driver-1", "veh-1",
                ReimbursementChargingType.HOME, "evd-full", null, 1000
        );
        var approved = service.approve(full.id(), null, "full");
        assertThat(approved.status()).isEqualTo(ReimbursementClaimStatus.APPROVED);
        assertThat(approved.approvedMinor()).isEqualTo(approved.claimedMinor());

        var rejected = service.submitClaim(
                "org-a", "fleet-1", "driver-1", null,
                ReimbursementChargingType.HOME, "evd-rej", null, 500
        );
        assertThat(service.reject(rejected.id(), "wrong vehicle").status())
                .isEqualTo(ReimbursementClaimStatus.REJECTED);
    }
}
