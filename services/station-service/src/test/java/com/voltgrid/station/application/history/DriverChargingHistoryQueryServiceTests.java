package com.voltgrid.station.application.history;

import com.voltgrid.station.application.InvalidPageSizeException;
import com.voltgrid.station.application.PageResult;
import com.voltgrid.station.application.tariff.TariffBillCalculator;
import com.voltgrid.station.domain.ChargingTransaction;
import com.voltgrid.station.domain.TransactionDataStatus;
import com.voltgrid.station.domain.TransactionStatus;
import com.voltgrid.station.domain.history.DriverChargingHistoryItem;
import com.voltgrid.station.domain.history.DriverHistoryExportMode;
import com.voltgrid.station.domain.history.DriverSessionLinkageSource;
import com.voltgrid.station.domain.history.DriverSessionOwnership;
import com.voltgrid.station.domain.receipt.ReceiptLifecycleStatus;
import com.voltgrid.station.domain.receipt.ReceiptPaymentStatus;
import com.voltgrid.station.domain.receipt.SessionReceipt;
import com.voltgrid.station.domain.tariff.RoundingPolicy;
import com.voltgrid.station.domain.tariff.SessionUsage;
import com.voltgrid.station.domain.tariff.TariffComponent;
import com.voltgrid.station.domain.tariff.TariffComponentType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DriverChargingHistoryQueryServiceTests {

    private static final Instant T0 = Instant.parse("2026-12-01T04:00:00Z");
    private static final Instant T1 = Instant.parse("2026-12-01T05:00:00Z");
    private static final Instant T2 = Instant.parse("2026-12-01T06:00:00Z");

    private final DriverChargingHistoryQueryService service = new DriverChargingHistoryQueryService();

    @Test
    void exportModeRemainsDisabled() {
        assertThat(service.exportMode()).isEqualTo(DriverHistoryExportMode.DISABLED);
        assertThat(service.isExportAllowed()).isFalse();
    }

    @Test
    void blankDriverSubjectReturnsEmptyPage() {
        PageResult<DriverChargingHistoryItem> page = service.list(
                List.of(candidate("driver-a", "org-1", "STATION-1", "tx-1", T1, null)),
                new DriverChargingHistoryPageFilter(" ", null, null, null),
                0,
                10
        );
        assertThat(page.totalElements()).isZero();
        assertThat(page.content()).isEmpty();
    }

    @Test
    void rejectsOversizedExplicitPageSize() {
        assertThatThrownBy(() -> service.list(
                List.of(),
                new DriverChargingHistoryPageFilter("driver-a", null, null, null),
                0,
                101
        )).isInstanceOf(InvalidPageSizeException.class);
    }

    @Test
    void returnsOnlyOwnedSessionsAndHidesForeignIds() {
        List<DriverChargingHistoryCandidate> candidates = List.of(
                candidate("driver-a", "org-1", "STATION-1", "tx-owned", T2, issuedReceipt("org-1", "STATION-1", "tx-owned")),
                candidate("driver-b", "org-1", "STATION-1", "tx-foreign", T1, null),
                candidate("driver-a", "org-2", "STATION-2", "tx-other-org", T0, null)
        );

        PageResult<DriverChargingHistoryItem> page = service.list(
                candidates,
                new DriverChargingHistoryPageFilter("driver-a", "org-1", null, null),
                0,
                10
        );

        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.content()).extracting(DriverChargingHistoryItem::transactionId)
                .containsExactly("tx-owned");
        assertThat(page.content().getFirst().receipt().missingReceipt()).isFalse();
        assertThat(page.content().getFirst().receipt().paymentStatus())
                .isEqualTo(ReceiptPaymentStatus.UNSETTLED);
        assertThat(page.content().getFirst().receipt().paidInvoiceClaim()).isFalse();
        assertThat(page.content().getFirst().exportAllowed()).isFalse();
    }

    @Test
    void paginationIsStableNewestLinkedFirst() {
        List<DriverChargingHistoryCandidate> candidates = List.of(
                candidate("driver-a", "org-1", "STATION-1", "tx-old", T0, null),
                candidate("driver-a", "org-1", "STATION-1", "tx-new", T2, null),
                candidate("driver-a", "org-1", "STATION-1", "tx-mid", T1, null)
        );

        PageResult<DriverChargingHistoryItem> first = service.list(
                candidates,
                new DriverChargingHistoryPageFilter("driver-a", null, null, null),
                0,
                2
        );
        PageResult<DriverChargingHistoryItem> second = service.list(
                candidates,
                new DriverChargingHistoryPageFilter("driver-a", null, null, null),
                1,
                2
        );

        assertThat(first.content()).extracting(DriverChargingHistoryItem::transactionId)
                .containsExactly("tx-new", "tx-mid");
        assertThat(first.hasNext()).isTrue();
        assertThat(second.content()).extracting(DriverChargingHistoryItem::transactionId)
                .containsExactly("tx-old");
        assertThat(second.hasNext()).isFalse();
    }

    @Test
    void missingReceiptIsTruthfulAndSupportReferenceFallsBack() {
        DriverChargingHistoryCandidate incomplete = candidate(
                "driver-a", "org-1", "STATION-1", "tx-incomplete", T1, null,
                TransactionStatus.ENDED, TransactionDataStatus.INCOMPLETE
        );

        PageResult<DriverChargingHistoryItem> page = service.list(
                List.of(incomplete),
                new DriverChargingHistoryPageFilter("driver-a", null, null, null),
                0,
                10
        );

        DriverChargingHistoryItem item = page.content().getFirst();
        assertThat(item.completenessStatus()).isEqualTo(TransactionDataStatus.INCOMPLETE);
        assertThat(item.receipt().missingReceipt()).isTrue();
        assertThat(item.receipt().totalLkr()).isNull();
        assertThat(item.supportReference()).isEqualTo("STATION-1:tx-incomplete");
    }

    @Test
    void requireOwnedDeniesForeignSessionWithoutLeak() {
        List<DriverChargingHistoryCandidate> candidates = List.of(
                candidate("driver-a", "org-1", "STATION-1", "tx-owned", T1, null)
        );

        Optional<DriverChargingHistoryItem> denied = service.requireOwned(
                candidates, "driver-b", "org-1", "STATION-1", "tx-owned"
        );
        Optional<DriverChargingHistoryItem> allowed = service.requireOwned(
                candidates, "driver-a", "org-1", "STATION-1", "tx-owned"
        );

        assertThat(denied).isEmpty();
        assertThat(allowed).isPresent();
        assertThat(allowed.get().transactionId()).isEqualTo("tx-owned");
    }

    @Test
    void dropsMismatchedOwnershipTransactionWiring() {
        DriverSessionOwnership ownership = ownership("driver-a", "org-1", "STATION-1", "tx-a", T1);
        ChargingTransaction otherTx = txn("STATION-1", "tx-b", TransactionStatus.ENDED);
        DriverChargingHistoryCandidate bad = new DriverChargingHistoryCandidate(
                ownership, otherTx, TransactionDataStatus.COMPLETE, null
        );

        PageResult<DriverChargingHistoryItem> page = service.list(
                List.of(bad),
                new DriverChargingHistoryPageFilter("driver-a", null, null, null),
                0,
                10
        );
        assertThat(page.totalElements()).isZero();
    }

    private static DriverChargingHistoryCandidate candidate(
            String driver,
            String org,
            String station,
            String txId,
            Instant linkedAt,
            SessionReceipt receipt
    ) {
        return candidate(driver, org, station, txId, linkedAt, receipt,
                TransactionStatus.ENDED, TransactionDataStatus.COMPLETE);
    }

    private static DriverChargingHistoryCandidate candidate(
            String driver,
            String org,
            String station,
            String txId,
            Instant linkedAt,
            SessionReceipt receipt,
            TransactionStatus status,
            TransactionDataStatus completeness
    ) {
        return new DriverChargingHistoryCandidate(
                ownership(driver, org, station, txId, linkedAt),
                txn(station, txId, status),
                completeness,
                receipt
        );
    }

    private static DriverSessionOwnership ownership(
            String driver, String org, String station, String txId, Instant linkedAt
    ) {
        return new DriverSessionOwnership(
                "own-" + txId,
                org,
                driver,
                station,
                txId,
                linkedAt,
                DriverSessionLinkageSource.AUTHORIZATION_ACCEPT,
                "fp-" + driver
        );
    }

    private static ChargingTransaction txn(String station, String txId, TransactionStatus status) {
        return new ChargingTransaction(
                station,
                txId,
                1,
                1,
                status,
                Instant.parse("2026-12-01T03:00:00Z"),
                status == TransactionStatus.ENDED ? Instant.parse("2026-12-01T03:30:00Z") : null,
                3
        );
    }

    private static SessionReceipt issuedReceipt(String org, String station, String txId) {
        var usage = SessionUsage.estimate(BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO);
        var components = List.of(new TariffComponent(TariffComponentType.SESSION, new BigDecimal("100.00"), null));
        var bill = new TariffBillCalculator().calculate(components, usage, RoundingPolicy.HALF_UP_SCALE_2);
        return new SessionReceipt(
                "receipt-" + txId, org, "VG-R-" + txId, 1L, station, txId,
                "site-1", 1, "quote-1", "tariff-1", "LKR", "Asia/Colombo",
                RoundingPolicy.HALF_UP_SCALE_2, ReceiptLifecycleStatus.ISSUED,
                ReceiptPaymentStatus.UNSETTLED, null, components, usage, bill, null,
                Instant.parse("2026-12-01T03:40:00Z"), Instant.parse("2026-12-01T03:40:00Z"), "finance"
        );
    }
}
